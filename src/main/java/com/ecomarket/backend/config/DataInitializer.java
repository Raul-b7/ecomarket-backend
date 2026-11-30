package com.ecomarket.backend.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.env.Environment;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.ecomarket.backend.model.Categoria;
import com.ecomarket.backend.model.Rol;
import com.ecomarket.backend.model.Usuario;
import com.ecomarket.backend.repository.CategoriaRepository;
import com.ecomarket.backend.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Prepara los datos iniciales al arrancar la aplicación. Es idempotente: si se ejecuta
 * varias veces, no duplica nada.
 * <ol>
 * <li>Crea las 3 categorías si no existen.</li>
 * <li>Migra los productos de formatos anteriores (slug como _id, o campo "id" + "categoria")
 * al formato actual: _id ObjectId, campo "slug", "categoriaId" con el ObjectId de la
 * categoría, stock inicial e imágenes con tilde. Antes de migrar, respalda los datos.</li>
 * <li>Crea los usuarios de demostración (ADMIN, VENDEDOR y CLIENTE) leyendo sus datos de
 * las variables SEED_* del .env.</li>
 * </ol>
 * Se puede desactivar con la propiedad ecomarket.inicializar-datos=false (lo usan los tests).
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "ecomarket.inicializar-datos", havingValue = "true", matchIfMissing = true)
public class DataInitializer implements CommandLineRunner {

    static final int STOCK_INICIAL = 50;

    static final String PRODUCTOS = "productos";
    static final String CATEGORIAS = "categorias";
    static final String RESPALDO_PRODUCTOS = "productos_respaldo_paso2";
    static final String RESPALDO_CATEGORIAS = "categorias_respaldo_paso2";
    static final String DETALLES_ANTIGUOS = "detalles_boleta";
    private static final int TIPO_BSON_STRING = 2;

    /** Categorías iniciales: slug → nombre. */
    static final Map<String, String> CATEGORIAS_INICIALES = new LinkedHashMap<>();

    static {
        CATEGORIAS_INICIALES.put("hogar-sustentable", "Hogar Sustentable");
        CATEGORIAS_INICIALES.put("cuidado-personal", "Cuidado Personal");
        CATEGORIAS_INICIALES.put("alimentos-organicos", "Alimentos Orgánicos");
    }

    /** Correcciones de rutas de imagen: texto sin tilde → texto correcto. */
    private static final Map<String, String> CORRECCIONES_IMAGEN = Map.of(
            "/image/Jabon artesanal de avena-1.png", "/image/Jabón artesanal de avena-1.png",
            "/image/Shampoo solido natural-1.png", "/image/Shampoo sólido natural-1.png");

    private static final Map<Rol, String> NOMBRES_DEMO = Map.of(
            Rol.ADMIN, "Administrador EcoMarket",
            Rol.VENDEDOR, "Vendedor EcoMarket",
            Rol.CLIENTE, "Cliente EcoMarket");

    private final MongoTemplate mongoTemplate;
    private final CategoriaRepository categoriaRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;

    @Override
    public void run(String... args) {
        List<String> resumen = new ArrayList<>();
        respaldarSiHayDatosAntiguos(resumen);
        Map<String, String> idCategoriaPorSlug = crearCategorias(resumen);
        migrarProductos(idCategoriaPorSlug, resumen);
        crearUsuariosDemo(resumen);
        eliminarColeccionDetallesVacia(resumen);
        verificar(resumen);
        resumen.forEach(linea -> log.info("[datos] {}", linea));
    }

    // ---------------------------------------------------------------------------------
    // Reglas de conversión (estáticas para poder probarlas sin base de datos)
    // ---------------------------------------------------------------------------------

    /** Devuelve la ruta de imagen corregida, o la misma si no hay nada que corregir. */
    static String corregirImagen(String imagen) {
        return imagen == null ? null : CORRECCIONES_IMAGEN.getOrDefault(imagen, imagen);
    }

    /** Un documento es "antiguo" si su _id es un texto (slug) en vez de un ObjectId, o si no tiene slug. */
    static boolean esFormatoAntiguo(Document documento) {
        return !(documento.get("_id") instanceof ObjectId) || documento.get("slug") == null;
    }

    /** Obtiene el slug de un producto en cualquiera de los formatos antiguos. */
    static String slugAntiguo(Document producto) {
        if (producto.get("_id") instanceof String slugComoId) {
            return slugComoId;
        }
        return producto.getString("id");
    }

    /** Obtiene el slug de la categoría de un producto en cualquiera de los formatos antiguos. */
    static String slugCategoriaAntiguo(Document producto) {
        String categoria = producto.getString("categoria");
        return categoria != null ? categoria : producto.getString("categoriaId");
    }

    /**
     * Convierte un producto antiguo al formato actual. Devuelve un documento nuevo sin _id
     * (MongoDB le asigna un ObjectId al insertarlo); no modifica el original.
     */
    static Document convertirProducto(Document antiguo, Map<String, String> idCategoriaPorSlug) {
        String slug = slugAntiguo(antiguo);
        if (slug == null || slug.isBlank()) {
            throw new IllegalStateException("Producto sin slug: " + antiguo.get("_id"));
        }
        String slugCategoria = slugCategoriaAntiguo(antiguo);
        String categoriaId = idCategoriaPorSlug.get(slugCategoria);
        if (categoriaId == null) {
            throw new IllegalStateException("Categoría desconocida '" + slugCategoria + "' en producto " + slug);
        }
        if (!(antiguo.get("precio") instanceof Number precio)) {
            throw new IllegalStateException("Producto sin precio: " + slug);
        }
        return new Document("slug", slug)
                .append("nombre", antiguo.getString("nombre"))
                .append("descripcion", antiguo.getString("descripcion"))
                .append("precio", precio.intValue())
                .append("stock", STOCK_INICIAL)
                .append("imagen", corregirImagen(antiguo.getString("imagen")))
                .append("alt", antiguo.getString("alt"))
                .append("categoriaId", categoriaId);
    }

    // ---------------------------------------------------------------------------------
    // Pasos de la inicialización
    // ---------------------------------------------------------------------------------

    private void respaldarSiHayDatosAntiguos(List<String> resumen) {
        respaldar(CATEGORIAS, RESPALDO_CATEGORIAS, resumen);
        respaldar(PRODUCTOS, RESPALDO_PRODUCTOS, resumen);
    }

    private void respaldar(String coleccion, String respaldo, List<String> resumen) {
        List<Document> documentos = mongoTemplate.findAll(Document.class, coleccion);
        boolean hayAntiguos = documentos.stream().anyMatch(DataInitializer::esFormatoAntiguo);
        if (!hayAntiguos || mongoTemplate.collectionExists(respaldo)) {
            return;
        }
        mongoTemplate.insert(documentos, respaldo);
        resumen.add("Respaldo creado: " + documentos.size() + " documentos de '" + coleccion + "' en '" + respaldo + "'");
    }

    /** Crea las categorías que falten y elimina las de formato antiguo. Devuelve slug → id. */
    private Map<String, String> crearCategorias(List<String> resumen) {
        int creadas = 0;
        Map<String, String> idPorSlug = new LinkedHashMap<>();
        for (Map.Entry<String, String> definicion : CATEGORIAS_INICIALES.entrySet()) {
            String slug = definicion.getKey();
            Categoria categoria = categoriaRepository.findBySlug(slug).orElse(null);
            if (categoria == null) {
                categoria = categoriaRepository.save(
                        Categoria.builder().nombre(definicion.getValue()).slug(slug).build());
                creadas++;
            }
            idPorSlug.put(slug, categoria.getId());
        }
        // Categorías del formato antiguo: su _id era el slug (texto, tipo BSON 2).
        long antiguasEliminadas = mongoTemplate.remove(
                Query.query(Criteria.where("_id").type(TIPO_BSON_STRING)), CATEGORIAS).getDeletedCount();
        resumen.add("Categorías creadas: " + creadas + " | antiguas eliminadas: " + antiguasEliminadas);
        return idPorSlug;
    }

    private void migrarProductos(Map<String, String> idCategoriaPorSlug, List<String> resumen) {
        int migrados = 0;
        List<String> imagenesCorregidas = new ArrayList<>();
        for (Document antiguo : mongoTemplate.findAll(Document.class, PRODUCTOS)) {
            if (!esFormatoAntiguo(antiguo)) {
                continue;
            }
            Document nuevo = convertirProducto(antiguo, idCategoriaPorSlug);
            if (!Objects.equals(antiguo.getString("imagen"), nuevo.getString("imagen"))) {
                imagenesCorregidas.add(nuevo.getString("imagen"));
            }
            Query mismoSlug = Query.query(Criteria.where("slug").is(nuevo.getString("slug")));
            if (!mongoTemplate.exists(mismoSlug, PRODUCTOS)) {
                mongoTemplate.insert(nuevo, PRODUCTOS);
            }
            mongoTemplate.remove(Query.query(Criteria.where("_id").is(antiguo.get("_id"))), PRODUCTOS);
            migrados++;
        }
        resumen.add("Productos migrados: " + migrados + " | imágenes corregidas: " + imagenesCorregidas);
    }

    private void crearUsuariosDemo(List<String> resumen) {
        for (Rol rol : Rol.values()) {
            String email = environment.getProperty("SEED_" + rol + "_EMAIL");
            String password = environment.getProperty("SEED_" + rol + "_PASSWORD");
            if (email == null || email.isBlank() || password == null || password.isBlank()) {
                resumen.add("Usuario " + rol + ": NO creado, faltan SEED_" + rol + "_EMAIL o SEED_" + rol + "_PASSWORD en el .env");
                continue;
            }
            if (usuarioRepository.existsByEmail(email)) {
                resumen.add("Usuario " + rol + ": ya existía");
                continue;
            }
            usuarioRepository.save(Usuario.builder()
                    .nombre(NOMBRES_DEMO.get(rol))
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .rol(rol)
                    .activo(true)
                    .build());
            resumen.add("Usuario " + rol + ": creado");
        }
    }

    /** La colección de detalles quedó obsoleta (el detalle ahora va embebido en la boleta). */
    private void eliminarColeccionDetallesVacia(List<String> resumen) {
        if (mongoTemplate.collectionExists(DETALLES_ANTIGUOS)
                && mongoTemplate.getCollection(DETALLES_ANTIGUOS).countDocuments() == 0) {
            mongoTemplate.dropCollection(DETALLES_ANTIGUOS);
            resumen.add("Colección vacía '" + DETALLES_ANTIGUOS + "' eliminada");
        }
    }

    private void verificar(List<String> resumen) {
        Set<String> idsCategorias = categoriaRepository.findAll().stream()
                .map(Categoria::getId).collect(Collectors.toSet());
        List<Document> productos = mongoTemplate.findAll(Document.class, PRODUCTOS);
        List<String> problemas = new ArrayList<>();
        for (Document p : productos) {
            String nombre = String.valueOf(p.get("slug") != null ? p.get("slug") : p.get("_id"));
            if (esFormatoAntiguo(p)) {
                problemas.add(nombre + ": formato antiguo");
            }
            if (!idsCategorias.contains(p.getString("categoriaId"))) {
                problemas.add(nombre + ": categoriaId inválido");
            }
            if (!(p.get("stock") instanceof Number stock) || stock.intValue() < 0) {
                problemas.add(nombre + ": stock inválido");
            }
        }
        resumen.add("Verificación: " + idsCategorias.size() + " categorías, " + productos.size() + " productos, "
                + usuarioRepository.count() + " usuarios, "
                + (problemas.isEmpty() ? "sin problemas" : problemas.size() + " problemas: " + problemas));
    }
}
