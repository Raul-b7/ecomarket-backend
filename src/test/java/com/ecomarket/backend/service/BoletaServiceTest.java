package com.ecomarket.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
        miel = Producto.builder().id("miel").nombre("Miel orgánica 500g").precio(7990).stock(10).build();
        jabon = Producto.builder().id("jabon").nombre("Jabón artesanal de avena").precio(3490).stock(1).build();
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

        assertThat(boleta.subtotal()).isEqualTo(2 * 7990 + 3490);
        assertThat(boleta.descuento()).isZero();
        assertThat(boleta.envio()).isEqualTo(2990);
        assertThat(boleta.total()).isEqualTo(19470 + 2990);
        assertThat(boleta.numero()).isEqualTo(8L);
        assertThat(boleta.estado()).isEqualTo(EstadoBoleta.PAGADA);
        assertThat(boleta.usuarioId()).isEqualTo(USUARIO);
        assertThat(boleta.detalles()).hasSize(2);
        assertThat(boleta.detalles().get(0).subtotal()).isEqualTo(15980);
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
        assertThat(boleta.descuento()).isEqualTo(1947);
        assertThat(boleta.total()).isEqualTo(19470 - 1947 + 2990);
    }

    @Test
    void descuentoSeRedondeaAlPesoComoEnElFrontend() {
        assertThat(BoletaService.calcularDescuento(3495, "ECO10")).isEqualTo(350);
        assertThat(BoletaService.calcularDescuento(3494, "ECO10")).isEqualTo(349);
        assertThat(BoletaService.calcularDescuento(3495, null)).isZero();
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
