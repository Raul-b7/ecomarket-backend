package com.ecomarket.backend.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import com.ecomarket.backend.model.Boleta;
import com.ecomarket.backend.model.DetalleBoleta;
import com.ecomarket.backend.model.EstadoBoleta;
import com.ecomarket.backend.model.Usuario;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** DTOs de boletas (compras). */
public final class BoletaDtos {

    private BoletaDtos() {
    }

    @Schema(description = "Un producto del carrito")
    public record ItemCompraRequest(
            @Schema(description = "Id (ObjectId) del producto")
            @NotBlank(message = "El producto es obligatorio")
            String productoId,

            @Schema(example = "2")
            @NotNull(message = "La cantidad es obligatoria")
            @Min(value = 1, message = "La cantidad mínima es 1")
            @Max(value = 99, message = "La cantidad máxima es 99")
            Integer cantidad) {
    }

    @Schema(description = "Datos para crear una compra")
    public record BoletaRequest(
            @Valid
            @NotEmpty(message = "El carrito está vacío")
            List<ItemCompraRequest> items,

            @Schema(example = "ECO10", description = "Opcional")
            String cupon,

            @Schema(example = "Av. Central 123, Santiago", description = "Opcional; usa la dirección del usuario si se omite")
            @Size(max = 300, message = "La dirección de envío admite máximo 300 caracteres")
            String direccionEnvio) {

        public BoletaRequest(List<ItemCompraRequest> items, String cupon) {
            this(items, cupon, null);
        }
    }

    @Schema(description = "Línea de la boleta")
    public record DetalleBoletaResponse(String productoId, String nombreProducto, BigDecimal precioUnitario,
            Integer cantidad, BigDecimal subtotal) {

        public static DetalleBoletaResponse de(DetalleBoleta d) {
            return new DetalleBoletaResponse(d.getProductoId(), d.getNombreProducto(), d.getPrecioUnitario(),
                    d.getCantidad(), d.getSubtotal());
        }
    }

    @Schema(description = "Boleta con su detalle y los datos del cliente")
    public record BoletaResponse(
            String id,
            @Schema(example = "1") Long numero,
            Instant fecha,
            String usuarioId,
            @Schema(example = "Ana Pérez", description = "Null si el usuario ya no existe") String usuarioNombre,
            @Schema(example = "ana@correo.cl", description = "Null si el usuario ya no existe") String usuarioEmail,
            @Schema(example = "Av. Central 123, Santiago") String direccionEnvio,
            @Schema(example = "15980.00") BigDecimal subtotal,
            @Schema(example = "1598.00") BigDecimal descuento,
            @Schema(example = "ECO10") String cupon,
            @Schema(example = "2990.00") BigDecimal envio,
            @Schema(example = "17372.00") BigDecimal total,
            EstadoBoleta estado,
            List<DetalleBoletaResponse> detalles) {

        /** @param cliente usuario dueño de la boleta; puede ser null si fue eliminado. */
        public static BoletaResponse de(Boleta b, Usuario cliente) {
            return new BoletaResponse(b.getId(), b.getNumero(), b.getFecha(), b.getUsuarioId(),
                    cliente != null ? cliente.getNombre() : null, cliente != null ? cliente.getEmail() : null,
                    b.getDireccionEnvio(), b.getSubtotal(), b.getDescuento(), b.getCupon(), b.getEnvio(),
                    b.getTotal(), b.getEstado(), b.getDetalles().stream().map(DetalleBoletaResponse::de).toList());
        }
    }
}
