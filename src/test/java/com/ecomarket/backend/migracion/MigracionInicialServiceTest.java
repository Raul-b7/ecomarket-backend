package com.ecomarket.backend.migracion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.bson.Document;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;

/** Tests de las reglas de conversión, sin conectarse a la base de datos. */
class MigracionInicialServiceTest {

    @Test
    void corrigeTildesEnImagenDeJabonYShampoo() {
        assertThat(MigracionInicialService.corregirImagen("/image/Jabon artesanal de avena-1.png"))
                .isEqualTo("/image/Jabón artesanal de avena-1.png");
        assertThat(MigracionInicialService.corregirImagen("/image/Shampoo solido natural-1.png"))
                .isEqualTo("/image/Shampoo sólido natural-1.png");
    }

    @Test
    void noCambiaImagenesQueYaEstanBien() {
        String correcta = "/image/Miel orgánica 500g-1.png";
        assertThat(MigracionInicialService.corregirImagen(correcta)).isEqualTo(correcta);
        assertThat(MigracionInicialService.corregirImagen("/image/Jabón artesanal de avena-1.png"))
                .isEqualTo("/image/Jabón artesanal de avena-1.png");
        assertThat(MigracionInicialService.corregirImagen(null)).isNull();
    }

    @Test
    void convierteProductoAntiguoAlFormatoNuevo() {
        Document antiguo = new Document("_id", new ObjectId())
                .append("id", "jabon-artesanal-de-avena")
                .append("categoria", "cuidado-personal")
                .append("nombre", "Jabón artesanal de avena")
                .append("descripcion", "Jabón suave")
                .append("precio", 3490.0)
                .append("imagen", "/image/Jabon artesanal de avena-1.png")
                .append("alt", "Jabón de avena");

        Document nuevo = MigracionInicialService.convertirProducto(antiguo);

        assertThat(nuevo.get("_id")).isEqualTo("jabon-artesanal-de-avena");
        assertThat(nuevo.getString("categoriaId")).isEqualTo("cuidado-personal");
        assertThat(nuevo.get("precio")).isEqualTo(3490);
        assertThat(nuevo.get("stock")).isEqualTo(MigracionInicialService.STOCK_INICIAL);
        assertThat(nuevo.getString("imagen")).isEqualTo("/image/Jabón artesanal de avena-1.png");
        assertThat(nuevo.containsKey("id")).isFalse();
        assertThat(nuevo.containsKey("categoria")).isFalse();
    }

    @Test
    void respetaStockSiYaExistia() {
        Document antiguo = new Document("_id", new ObjectId())
                .append("id", "miel-organica-500g").append("categoria", "alimentos-organicos")
                .append("precio", 7990).append("stock", 5);

        assertThat(MigracionInicialService.convertirProducto(antiguo).get("stock")).isEqualTo(5);
    }

    @Test
    void fallaSiElProductoNoTieneSlug() {
        Document sinSlug = new Document("_id", new ObjectId()).append("precio", 1000);

        assertThatThrownBy(() -> MigracionInicialService.convertirProducto(sinSlug))
                .isInstanceOf(IllegalStateException.class);
    }
}
