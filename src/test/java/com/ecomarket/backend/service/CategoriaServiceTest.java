package com.ecomarket.backend.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.ecomarket.backend.dto.CategoriaDtos.CategoriaRequest;
import com.ecomarket.backend.exception.ConflictoException;
import com.ecomarket.backend.model.Categoria;
import com.ecomarket.backend.repository.CategoriaRepository;
import com.ecomarket.backend.repository.ProductoRepository;

@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;
    @Mock
    private ProductoRepository productoRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void noSePuedeEliminarUnaCategoriaConProductos() {
        Categoria hogar = Categoria.builder().id("cat-1").nombre("Hogar Sustentable").slug("hogar-sustentable").build();
        when(categoriaRepository.findById("cat-1")).thenReturn(Optional.of(hogar));
        when(productoRepository.existsByCategoriaId("cat-1")).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.eliminar("cat-1"))
                .isInstanceOf(ConflictoException.class)
                .hasMessageContaining("tiene productos");
        verify(categoriaRepository, never()).delete(any());
    }

    @Test
    void eliminaUnaCategoriaSinProductos() {
        Categoria vacia = Categoria.builder().id("cat-9").nombre("Vacía").slug("vacia").build();
        when(categoriaRepository.findById("cat-9")).thenReturn(Optional.of(vacia));
        when(productoRepository.existsByCategoriaId("cat-9")).thenReturn(false);

        categoriaService.eliminar("cat-9");

        verify(categoriaRepository).delete(vacia);
    }

    @Test
    void crearConSlugDuplicadoDaConflicto() {
        when(categoriaRepository.existsBySlug("hogar-sustentable")).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.crear(new CategoriaRequest("Hogar", "hogar-sustentable")))
                .isInstanceOf(ConflictoException.class);
    }
}
