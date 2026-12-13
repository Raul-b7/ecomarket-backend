package com.ecomarket.backend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecomarket.backend.dto.ProductoDtos.ProductoRequest;
import com.ecomarket.backend.dto.ProductoDtos.ProductoResponse;
import com.ecomarket.backend.exception.ConflictoException;
import com.ecomarket.backend.exception.RecursoNoEncontradoException;
import com.ecomarket.backend.model.Categoria;
import com.ecomarket.backend.model.Producto;
import com.ecomarket.backend.repository.CategoriaRepository;
import com.ecomarket.backend.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private CategoriaRepository categoriaRepository;

    @InjectMocks
    private ProductoService productoService;

    private final Categoria alimentos = Categoria.builder().id("cat-1").nombre("Alimentos Orgánicos")
            .slug("alimentos-organicos").build();

    private static ProductoRequest request(String slug, String categoriaId) {
        return new ProductoRequest(slug, "ECO-MIEL-500", "Miel orgánica 500g", "Miel pura",
                new BigDecimal("7990.50"), 50, 5, "/image/miel.png", "Miel", categoriaId);
    }

    @Test
    void crearGuardaElProductoYDevuelveSuCategoria() {
        when(productoRepository.existsBySlug("miel-organica-500g")).thenReturn(false);
        when(categoriaRepository.findById("cat-1")).thenReturn(Optional.of(alimentos));
        when(productoRepository.save(any(Producto.class))).thenAnswer(inv -> {
            Producto p = inv.getArgument(0);
            p.setId("prod-1");
            return p;
        });

        ProductoResponse creado = productoService.crear(request("miel-organica-500g", "cat-1"));

        assertThat(creado.id()).isEqualTo("prod-1");
        assertThat(creado.codigo()).isEqualTo("ECO-MIEL-500");
        assertThat(creado.stock()).isEqualTo(50);
        assertThat(creado.precio()).isEqualByComparingTo("7990.50");
        assertThat(creado.stockCritico()).isEqualTo(5);
        assertThat(creado.categoriaSlug()).isEqualTo("alimentos-organicos");
    }

    @Test
    void crearConSlugDuplicadoDaConflicto() {
        when(productoRepository.existsBySlug("miel-organica-500g")).thenReturn(true);

        assertThatThrownBy(() -> productoService.crear(request("miel-organica-500g", "cat-1")))
                .isInstanceOf(ConflictoException.class);
        verify(productoRepository, never()).save(any());
    }

    @Test
    void crearConCategoriaInexistenteDaError404() {
        when(productoRepository.existsBySlug("miel-organica-500g")).thenReturn(false);
        when(categoriaRepository.findById("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.crear(request("miel-organica-500g", "no-existe")))
                .isInstanceOf(RecursoNoEncontradoException.class);
        verify(productoRepository, never()).save(any());
    }

    @Test
    void actualizarConSlugDeOtroProductoDaConflicto() {
        Producto existente = Producto.builder().id("prod-1").slug("miel-organica-500g").build();
        Producto otro = Producto.builder().id("prod-2").slug("quinoa-organica-500g").build();
        when(productoRepository.findById("prod-1")).thenReturn(Optional.of(existente));
        when(productoRepository.findBySlug("quinoa-organica-500g")).thenReturn(Optional.of(otro));

        assertThatThrownBy(() -> productoService.actualizar("prod-1", request("quinoa-organica-500g", "cat-1")))
                .isInstanceOf(ConflictoException.class);
    }

    @Test
    void listarFiltraPorSlugDeCategoria() {
        Producto miel = Producto.builder().id("prod-1").slug("miel").categoriaId("cat-1").build();
        when(categoriaRepository.findAll()).thenReturn(List.of(alimentos));
        when(categoriaRepository.findBySlug("alimentos-organicos")).thenReturn(Optional.of(alimentos));
        when(productoRepository.findByCategoriaId("cat-1")).thenReturn(List.of(miel));

        List<ProductoResponse> productos = productoService.listar("alimentos-organicos");

        assertThat(productos).extracting(ProductoResponse::slug).containsExactly("miel");
        assertThat(productos.get(0).categoriaNombre()).isEqualTo("Alimentos Orgánicos");
    }

    @Test
    void listarConCategoriaInexistenteDaError404() {
        when(categoriaRepository.findAll()).thenReturn(List.of());
        when(categoriaRepository.findBySlug("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.listar("no-existe"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void eliminarProductoInexistenteDaError404() {
        when(productoRepository.findById("no-existe")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productoService.eliminar("no-existe"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }
}
