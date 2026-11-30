package com.ecomarket.backend.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

/** Tests de las reglas de conversión del DataInitializer, sin conectarse a la base de datos. */
class DataInitializerTest {

    private static final String ID_CUIDADO = new ObjectId().toHexString();
    private static final Map<String, String> CATEGORIAS = Map.of("cuidado-personal", ID_CUIDADO);

    @Test
    void corrigeLasDosRutasDeImagenSinTilde() {
        assertThat(DataInitializer.corregirImagen("/image/Jabon artesanal de avena-1.png"))
                .isEqualTo("/image/Jabón artesanal de avena-1.png");
        assertThat(DataInitializer.corregirImagen("/image/Shampoo solido natural-1.png"))
                .isEqualTo("/image/Shampoo sólido natural-1.png");
    }

    @Test
    void noCambiaImagenesQueYaEstanBien() {
        assertThat(DataInitializer.corregirImagen("/image/Miel orgánica 500g-1.png"))
                .isEqualTo("/image/Miel orgánica 500g-1.png");
        assertThat(DataInitializer.corregirImagen(null)).isNull();
    }

    @Test
    void corrigeTextosQueSoloDifierenEnTildesOMayusculas() {
        assertThat(DataInitializer.textoCorregido("Miel organica 500g", "Miel orgánica 500g"))
                .isEqualTo("Miel orgánica 500g");
        assertThat(DataInitializer.textoCorregido("shampoo solido natural", "Shampoo sólido natural"))
                .isEqualTo("Shampoo sólido natural");
        assertThat(DataInitializer.textoCorregido("/image/Quinoa organica 500g-1.png", "/image/Quinoa orgánica 500g-1.png"))
                .isEqualTo("/image/Quinoa orgánica 500g-1.png");
    }

    @Test
    void noPisaTextosCorrectosNiEditadosPorElAdmin() {
        assertThat(DataInitializer.textoCorregido("Miel orgánica 500g", "Miel orgánica 500g")).isNull();
        assertThat(DataInitializer.textoCorregido("Miel de ulmo 1kg", "Miel orgánica 500g")).isNull();
        assertThat(DataInitializer.textoCorregido(null, "Miel orgánica 500g")).isNull();
    }

    @Test
    void corrigeLasDosErratasConocidas() {
        assertThat(DataInitializer.textoCorregido(
                "Barra de shampoo libre de sulfatos, formmulada con ingredientes de origen natural.",
                "Barra de shampoo libre de sulfatos, formulada con ingredientes de origen natural."))
                .isEqualTo("Barra de shampoo libre de sulfatos, formulada con ingredientes de origen natural.");
        assertThat(DataInitializer.textoCorregido(
                "Jabon elaborado de forma artesanal con avena y aceite vegetales, apto para piel sensible.",
                "Jabón elaborado de forma artesanal con avena y aceites vegetales, apto para piel sensible."))
                .isEqualTo("Jabón elaborado de forma artesanal con avena y aceites vegetales, apto para piel sensible.");
    }

    @Test
    void tieneTextosCorrectosParaLosSeisProductos() {
        assertThat(DataInitializer.TEXTOS_CORRECTOS).hasSize(6);
    }

    @Test
    void detectaFormatosAntiguosYActual() {
        Document original = new Document("_id", new ObjectId()).append("id", "miel-organica-500g");
        Document conSlugComoId = new Document("_id", "miel-organica-500g");
        Document actual = new Document("_id", new ObjectId()).append("slug", "miel-organica-500g");

        assertThat(DataInitializer.esFormatoAntiguo(original)).isTrue();
        assertThat(DataInitializer.esFormatoAntiguo(conSlugComoId)).isTrue();
        assertThat(DataInitializer.esFormatoAntiguo(actual)).isFalse();
    }

    @Test
    void convierteProductoDelFormatoOriginal() {
        Document original = new Document("_id", new ObjectId())
                .append("id", "jabon-artesanal-de-avena")
                .append("categoria", "cuidado-personal")
                .append("nombre", "Jabón artesanal de avena")
                .append("descripcion", "Jabón suave")
                .append("precio", 3490.0)
                .append("imagen", "/image/Jabon artesanal de avena-1.png")
                .append("alt", "Jabón de avena");

        Document nuevo = DataInitializer.convertirProducto(original, CATEGORIAS);

        assertThat(nuevo.containsKey("_id")).isFalse();
        assertThat(nuevo.getString("slug")).isEqualTo("jabon-artesanal-de-avena");
        assertThat(nuevo.getString("categoriaId")).isEqualTo(ID_CUIDADO);
        assertThat(nuevo.get("precio")).isEqualTo(3490);
        assertThat(nuevo.get("stock")).isEqualTo(DataInitializer.STOCK_INICIAL);
        assertThat(nuevo.getString("imagen")).isEqualTo("/image/Jabón artesanal de avena-1.png");
        assertThat(nuevo.containsKey("id")).isFalse();
        assertThat(nuevo.containsKey("categoria")).isFalse();
    }

    @Test
    void convierteProductoConSlugComoId() {
        Document conSlugComoId = new Document("_id", "shampoo-solido-natural")
                .append("categoriaId", "cuidado-personal")
                .append("nombre", "Shampoo sólido natural")
                .append("precio", 6990)
                .append("stock", 20)
                .append("imagen", "/image/Shampoo sólido natural-1.png");

        Document nuevo = DataInitializer.convertirProducto(conSlugComoId, CATEGORIAS);

        assertThat(nuevo.getString("slug")).isEqualTo("shampoo-solido-natural");
        assertThat(nuevo.getString("categoriaId")).isEqualTo(ID_CUIDADO);
        assertThat(nuevo.get("stock")).isEqualTo(DataInitializer.STOCK_INICIAL);
    }

    @Test
    void fallaSiLaCategoriaNoExiste() {
        Document producto = new Document("_id", "x").append("categoriaId", "inexistente").append("precio", 1);

        assertThatThrownBy(() -> DataInitializer.convertirProducto(producto, CATEGORIAS))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("inexistente");
    }

    @Test
    void fallaSiElProductoNoTieneSlug() {
        Document sinSlug = new Document("_id", new ObjectId()).append("precio", 1000);

        assertThatThrownBy(() -> DataInitializer.convertirProducto(sinSlug, CATEGORIAS))
                .isInstanceOf(IllegalStateException.class);
    }
}
