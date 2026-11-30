package com.ecomarket.backend.migracion;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import com.ecomarket.backend.model.Categoria;
import com.ecomarket.backend.repository.CategoriaRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Migración única de los productos cargados a mano en Atlas.
 * <ul>
 * <li>Respalda la colección "productos" en "productos_respaldo".</li>
 * <li>Crea las 3 categorías.</li>
 * <li>Usa el slug como _id, pasa "categoria" a "categoriaId", agrega stock y corrige
 * las rutas de imagen sin tilde.</li>
 * </ul>
 * Es idempotente: si se ejecuta dos veces, no duplica nada.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MigracionInicialService {

    static final String COLECCION_PRODUCTOS = "productos";
    static final String COLECCION_RESPALDO = "productos_respaldo";
    static final int STOCK_INICIAL = 20;

    static final List<Categoria> CATEGORIAS = List.of(
            Categoria.builder().id("alimentos-organicos").nombre("Alimentos orgánicos")
                    .descripcion("Alimentos de origen orgánico y producción responsable").build(),
            Categoria.builder().id("cuidado-personal").nombre("Cuidado personal")
                    .descripcion("Productos naturales para el cuidado personal").build(),
            Categoria.builder().id("hogar-sustentable").nombre("Hogar sustentable")
                    .descripcion("Artículos reutilizables para un hogar con menos residuos").build());

    /** Correcciones de nombres de imagen: texto sin tilde → texto correcto. */
    private static final Map<String, String> CORRECCIONES_IMAGEN = Map.of(
            "Jabon ", "Jabón ",
            "Shampoo solido ", "Shampoo sólido ");

    private final MongoTemplate mongoTemplate;
    private final CategoriaRepository categoriaRepository;

    /** Ejecuta la migración completa y devuelve un resumen con lo que hizo. */
    public List<String> ejecutar() {
        List<String> resumen = new ArrayList<>();
        respaldarProductos(resumen);
        crearCategorias(resumen);
        migrarProductos(resumen);
        verificar(resumen);
        resumen.forEach(linea -> log.info("[migracion] {}", linea));
        return resumen;
    }

    /** Devuelve la ruta de imagen con las tildes corregidas (si no hay nada que corregir, la deja igual). */
    static String corregirImagen(String imagen) {
        if (imagen == null) {
            return null;
        }
        String resultado = imagen;
        for (Map.Entry<String, String> correccion : CORRECCIONES_IMAGEN.entrySet()) {
            resultado = resultado.replace(correccion.getKey(), correccion.getValue());
        }
        return resultado;
    }

    /**
     * Convierte un documento antiguo al formato nuevo. Devuelve un documento nuevo,
     * no modifica el original.
     */
    static Document convertirProducto(Document antiguo) {
        String slug = antiguo.getString("id");
        if (slug == null || slug.isBlank()) {
            throw new IllegalStateException("Producto sin slug (campo 'id'): " + antiguo.get("_id"));
        }
        Object stock = antiguo.get("stock");
        return new Document("_id", slug)
                .append("nombre", antiguo.getString("nombre"))
                .append("descripcion", antiguo.getString("descripcion"))
                .append("precio", ((Number) antiguo.get("precio")).intValue())
                .append("stock", stock instanceof Number n ? n.intValue() : STOCK_INICIAL)
                .append("imagen", corregirImagen(antiguo.getString("imagen")))
                .append("alt", antiguo.getString("alt"))
                .append("categoriaId", antiguo.getString("categoria"));
    }

    private void respaldarProductos(List<String> resumen) {
        if (mongoTemplate.collectionExists(COLECCION_RESPALDO)) {
            resumen.add("Respaldo ya existía en '" + COLECCION_RESPALDO + "', no se sobrescribe");
            return;
        }
        List<Document> originales = mongoTemplate.findAll(Document.class, COLECCION_PRODUCTOS);
        mongoTemplate.insert(originales, COLECCION_RESPALDO);
        resumen.add("Respaldo creado: " + originales.size() + " productos en '" + COLECCION_RESPALDO + "'");
    }

    private void crearCategorias(List<String> resumen) {
        int creadas = 0;
        for (Categoria categoria : CATEGORIAS) {
            if (!categoriaRepository.existsById(categoria.getId())) {
                categoriaRepository.save(categoria);
                creadas++;
            }
        }
        resumen.add("Categorías creadas: " + creadas + " (ya existían: " + (CATEGORIAS.size() - creadas) + ")");
    }

    private void migrarProductos(List<String> resumen) {
        int migrados = 0;
        int yaMigrados = 0;
        List<String> imagenesCorregidas = new ArrayList<>();
        for (Document antiguo : mongoTemplate.findAll(Document.class, COLECCION_PRODUCTOS)) {
            if (antiguo.get("_id") instanceof String) {
                yaMigrados++;
                continue;
            }
            Document nuevo = convertirProducto(antiguo);
            if (!java.util.Objects.equals(antiguo.getString("imagen"), nuevo.getString("imagen"))) {
                imagenesCorregidas.add(nuevo.getString("imagen"));
            }
            Query porSlug = Query.query(Criteria.where("_id").is(nuevo.get("_id")));
            if (!mongoTemplate.exists(porSlug, COLECCION_PRODUCTOS)) {
                mongoTemplate.insert(nuevo, COLECCION_PRODUCTOS);
            }
            mongoTemplate.remove(Query.query(Criteria.where("_id").is(antiguo.get("_id"))), COLECCION_PRODUCTOS);
            migrados++;
        }
        resumen.add("Productos migrados: " + migrados + " (ya estaban migrados: " + yaMigrados + ")");
        resumen.add("Imágenes corregidas: " + imagenesCorregidas.size() + " " + imagenesCorregidas);
    }

    private void verificar(List<String> resumen) {
        Set<String> idsCategorias = categoriaRepository.findAll().stream()
                .map(Categoria::getId).collect(Collectors.toSet());
        List<Document> productos = mongoTemplate.findAll(Document.class, COLECCION_PRODUCTOS);
        List<String> problemas = new ArrayList<>();
        for (Document p : productos) {
            if (!(p.get("_id") instanceof String)) {
                problemas.add(p.get("_id") + ": _id no es slug");
            }
            if (!idsCategorias.contains(p.getString("categoriaId"))) {
                problemas.add(p.get("_id") + ": categoriaId inválido (" + p.get("categoriaId") + ")");
            }
            if (!(p.get("stock") instanceof Number n) || n.intValue() < 0) {
                problemas.add(p.get("_id") + ": stock inválido");
            }
        }
        resumen.add("Verificación: " + productos.size() + " productos, "
                + (problemas.isEmpty() ? "sin problemas" : problemas.size() + " problemas: " + problemas));
    }
}
