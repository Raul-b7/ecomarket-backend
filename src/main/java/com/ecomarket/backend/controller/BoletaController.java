package com.ecomarket.backend.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.ecomarket.backend.dto.BoletaDtos.BoletaRequest;
import com.ecomarket.backend.dto.BoletaDtos.BoletaResponse;
import com.ecomarket.backend.dto.ErrorResponse;
import com.ecomarket.backend.security.UsuarioAutenticado;
import com.ecomarket.backend.service.BoletaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Compras (órdenes). El usuario que compra se obtiene del token JWT. */
@Tag(name = "Boletas", description = "Compras de la tienda (órdenes)")
@RestController
@RequestMapping("/api/v1/boletas")
@RequiredArgsConstructor
public class BoletaController {

    private final BoletaService boletaService;

    @Operation(summary = "Crear una compra",
            description = "Valida stock, aplica el cupón ECO10 (10% sobre los productos), suma el envío de 2990, "
                    + "descuenta el stock y emite la boleta con número correlativo. Rol CLIENTE (o ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Boleta creada"),
            @ApiResponse(responseCode = "400", description = "Carrito vacío, cupón inválido o datos inválidos",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "El rol no puede comprar",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Producto no encontrado",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Stock insuficiente",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))) })
    @PostMapping
    public ResponseEntity<BoletaResponse> crear(@Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado usuario,
            @Valid @RequestBody BoletaRequest request) {
        BoletaResponse creada = boletaService.crear(usuario.id(), request);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(creada.id())
                .toUri();
        return ResponseEntity.created(ubicacion).body(creada);
    }

    @Operation(summary = "Listar todas las boletas", description = "Roles VENDEDOR y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de boletas"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rol sin permiso",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))) })
    @GetMapping
    public List<BoletaResponse> listar() {
        return boletaService.listar();
    }

    @Operation(summary = "Listar mis compras", description = "Boletas del usuario conectado. Rol CLIENTE (o ADMIN).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Boletas del usuario, de la más reciente a la más antigua"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rol sin permiso",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))) })
    @GetMapping("/mis-boletas")
    public List<BoletaResponse> misBoletas(
            @Parameter(hidden = true) @AuthenticationPrincipal UsuarioAutenticado usuario) {
        return boletaService.listarPorUsuario(usuario.id());
    }

    @Operation(summary = "Obtener una boleta por id", description = "Roles VENDEDOR y ADMIN.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Boleta encontrada"),
            @ApiResponse(responseCode = "401", description = "Sin token o token inválido",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Rol sin permiso",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))),
            @ApiResponse(responseCode = "404", description = "Boleta no encontrada",
                    content = @Content(schema = @Schema(implementation = ErrorResponse.class))) })
    @GetMapping("/{id}")
    public BoletaResponse obtener(@PathVariable String id) {
        return boletaService.obtener(id);
    }
}
