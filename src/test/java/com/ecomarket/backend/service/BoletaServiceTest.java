package com.ecomarket.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecomarket.backend.dto.BoletaDtos.BoletaRequest;
import com.ecomarket.backend.dto.BoletaDtos.BoletaResponse;
import com.ecomarket.backend.dto.BoletaDtos.ItemCompraRequest;
import com.ecomarket.backend.exception.RecursoNoEncontradoException;
import com.ecomarket.backend.exception.ReglaNegocioException;
import com.ecomarket.backend.exception.StockInsuficienteException;
import com.ecomarket.backend.model.Boleta;
import com.ecomarket.backend.model.EstadoBoleta;
import com.ecomarket.backend.model.Producto;
import com.ecomarket.backend.model.Usuario;
import com.ecomarket.backend.repository.BoletaRepository;
import com.ecomarket.backend.repository.ProductoRepository;

/** Tests de la lógica de compra, con repositorios simulados (Mockito). */
@ExtendWith(MockitoExtension.class)
class BoletaServiceTest {

    private static final String USUARIO = "usuario-1";

    @Mock
    private BoletaRepository boletaRepository;
    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private UsuarioService usuarioService;

    @InjectMocks
    private BoletaService boletaService;

    private Producto miel;
    private Producto jabon;

    @BeforeEach
    void preparar() {
        miel = Producto.builder().id("miel").nombre("Miel orgánica 500g")
                .precio(new BigDecimal("7990.00")).stock(10).build();
        jabon = Producto.builder().id("jabon").nombre("Jabón artesanal de avena")
                .precio(new BigDecimal("3490.00")).stock(1).build();
    }

    private static BoletaRequest compra(String cupon, ItemCompraRequest... items) {
        return new BoletaRequest(List.of(items), cupon);
    }

    private static ItemCompraRequest item(String productoId, int cantidad) {
        return new ItemCompraRequest(productoId, cantidad);
    }

    private void simularGuardadoDeBoleta() {
        when(boletaRepository.save(any(Boleta.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void compraCorrectaCalculaMontosDescuentaStockYNumeraLaBoleta() {
        when(productoRepository.findById("miel")).thenReturn(Optional.of(miel));
        when(productoRepository.findById("jabon")).thenReturn(Optional.of(jabon));
        when(boletaRepository.findTopByOrderByNumeroDesc())
                .thenReturn(Optional.of(Boleta.builder().numero(7L).build()));
        simularGuardadoDeBoleta();

        BoletaResponse boleta = boletaService.crear(USUARIO, compra(null, item("miel", 2), item("jabon", 1)));

        assertThat(boleta.subtotal()).isEqualByComparingTo("19470.00");
        assertThat(boleta.descuento()).isEqualByComparingTo("0.00");
        assertThat(boleta.envio()).isEqualByComparingTo("2990.00");
        assertThat(boleta.total()).isEqualByComparingTo("22460.00");
        assertThat(boleta.numero()).isEqualTo(8L);
        assertThat(boleta.estado()).isEqualTo(EstadoBoleta.PAGADA);
        assertThat(boleta.usuarioId()).isEqualTo(USUARIO);
        assertThat(boleta.detalles()).hasSize(2);
        assertThat(boleta.detalles().get(0).subtotal()).isEqualByComparingTo("15980.00");
        assertThat(miel.getStock()).isEqualTo(8);
        assertThat(jabon.getStock()).isZero();
        verify(productoRepository).saveAll(anyList());
    }

    @Test
    void laBoletaIncluyeNombreYEmailDelCliente() {
        when(usuarioService.buscar(USUARIO)).thenReturn(Usuario.builder().id(USUARIO).nombre("Ana Pérez")
                .email("ana@correo.cl").build());
        when(productoRepository.findById("miel")).thenReturn(Optional.of(miel));
        when(boletaRepository.findTopByOrderByNumeroDesc()).thenReturn(Optional.empty());
        simularGuardadoDeBoleta();

        BoletaResponse boleta = boletaService.crear(USUARIO, compra(null, item("miel", 1)));

        assertThat(boleta.usuarioNombre()).isEqualTo("Ana Pérez");
        assertThat(boleta.usuarioEmail()).isEqualTo("ana@correo.cl");
    }

    @Test
    void primeraBoletaTieneNumeroUno() {
        when(productoRepository.findById("miel")).thenReturn(Optional.of(miel));
        when(boletaRepository.findTopByOrderByNumeroDesc()).thenReturn(Optional.empty());
        simularGuardadoDeBoleta();

        assertThat(boletaService.crear(USUARIO, compra(null, item("miel", 1))).numero()).isEqualTo(1L);
    }

    @Test
    void cuponEco10DescuentaDiezPorCientoSoloSobreLosProductos() {
        when(productoRepository.findById("miel")).thenReturn(Optional.of(miel));
        when(productoRepository.findById("jabon")).thenReturn(Optional.of(jabon));
        when(boletaRepository.findTopByOrderByNumeroDesc()).thenReturn(Optional.empty());
        simularGuardadoDeBoleta();

        // Se acepta en minúsculas y con espacios: se normaliza a "ECO10".
        BoletaResponse boleta = boletaService.crear(USUARIO, compra(" eco10 ", item("miel", 2), item("jabon", 1)));

        assertThat(boleta.cupon()).isEqualTo("ECO10");
        assertThat(boleta.descuento()).isEqualByComparingTo("1947.00");
        assertThat(boleta.total()).isEqualByComparingTo("20513.00");
    }

    @Test
    void descuentoSeRedondeaADosDecimalesComoEnElFrontend() {
        assertThat(BoletaService.calcularDescuento(new BigDecimal("3495.00"), "ECO10"))
                .isEqualByComparingTo("349.50");
        assertThat(BoletaService.calcularDescuento(new BigDecimal("3495.05"), "ECO10"))
                .isEqualByComparingTo("349.51");
        assertThat(BoletaService.calcularDescuento(new BigDecimal("3495.00"), null))
                .isEqualByComparingTo("0.00");
    }

    @Test
    void conservaDecimalesEnElPrecioYSubtotalDeLaCompra() {
        Producto productoDecimal = Producto.builder().id("decimal").nombre("Producto decimal")
                .precio(new BigDecimal("12.35")).stock(2).build();
        when(productoRepository.findById("decimal")).thenReturn(Optional.of(productoDecimal));
        when(boletaRepository.findTopByOrderByNumeroDesc()).thenReturn(Optional.empty());
        simularGuardadoDeBoleta();

        BoletaResponse boleta = boletaService.crear(USUARIO, compra(null, item("decimal", 2)));

        assertThat(boleta.detalles().get(0).precioUnitario()).isEqualByComparingTo("12.35");
        assertThat(boleta.detalles().get(0).subtotal()).isEqualByComparingTo("24.70");
        assertThat(boleta.subtotal()).isEqualByComparingTo("24.70");
        assertThat(boleta.total()).isEqualByComparingTo("3014.70");
    }

    @Test
    void guardaLaDireccionDeEnvioIndicadaEnElCheckout() {
        when(productoRepository.findById("miel")).thenReturn(Optional.of(miel));
        when(boletaRepository.findTopByOrderByNumeroDesc()).thenReturn(Optional.empty());
        simularGuardadoDeBoleta();

        BoletaResponse boleta = boletaService.crear(USUARIO,
                new BoletaRequest(List.of(item("miel", 1)), null, "  Av. Central 123, Santiago  "));

        assertThat(boleta.direccionEnvio()).isEqualTo("Av. Central 123, Santiago");
    }

    @Test
    void usaLaDireccionDelPerfilCuandoLaPeticionNoIncluyeDireccion() {
        when(usuarioService.buscar(USUARIO)).thenReturn(
                Usuario.builder().id(USUARIO).direccion("Av. Guardada 456").build());
        when(productoRepository.findById("miel")).thenReturn(Optional.of(miel));
        when(boletaRepository.findTopByOrderByNumeroDesc()).thenReturn(Optional.empty());
        simularGuardadoDeBoleta();

        BoletaResponse boleta = boletaService.crear(USUARIO, compra(null, item("miel", 1)));

        assertThat(boleta.direccionEnvio()).isEqualTo("Av. Guardada 456");
    }

    @Test
    void cuponInexistenteDaError() {
        assertThatThrownBy(() -> boletaService.crear(USUARIO, compra("GRATIS", item("miel", 1))))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("GRATIS");
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void stockInsuficienteNoDescuentaNadaNiGuardaLaBoleta() {
        when(productoRepository.findById("miel")).thenReturn(Optional.of(miel));
        when(productoRepository.findById("jabon")).thenReturn(Optional.of(jabon));

        assertThatThrownBy(() -> boletaService.crear(USUARIO, compra(null, item("miel", 1), item("jabon", 2))))
                .isInstanceOf(StockInsuficienteException.class)
                .hasMessageContaining("Jabón artesanal de avena")
                .hasMessageContaining("disponible 1");

        assertThat(miel.getStock()).isEqualTo(10);
        assertThat(jabon.getStock()).isEqualTo(1);
        verify(productoRepository, never()).saveAll(anyList());
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void productoRepetidoEnElCarritoSumaCantidadesAntesDeValidarStock() {
        when(productoRepository.findById("jabon")).thenReturn(Optional.of(jabon));

        // 1 + 1 = 2 unidades, pero solo hay 1 en stock.
        assertThatThrownBy(() -> boletaService.crear(USUARIO, compra(null, item("jabon", 1), item("jabon", 1))))
                .isInstanceOf(StockInsuficienteException.class);
    }

    @Test
    void productoInexistenteDaError404() {
        when(productoRepository.findById("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> boletaService.crear(USUARIO, compra(null, item("no-existe", 1))))
                .isInstanceOf(RecursoNoEncontradoException.class)
                .hasMessageContaining("no-existe");
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void carritoVacioDaError() {
        assertThatThrownBy(() -> boletaService.crear(USUARIO, new BoletaRequest(List.of(), null)))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessage("El carrito está vacío");
        assertThatThrownBy(() -> boletaService.crear(USUARIO, new BoletaRequest(null, null)))
                .isInstanceOf(ReglaNegocioException.class);
        verify(boletaRepository, never()).save(any());
    }

    @Test
    void usuarioInexistenteDaError404() {
        when(usuarioService.buscar("fantasma")).thenThrow(new RecursoNoEncontradoException("Usuario", "fantasma"));

        assertThatThrownBy(() -> boletaService.crear("fantasma", compra(null, item("miel", 1))))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
