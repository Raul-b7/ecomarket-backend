package com.ecomarket.backend.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.ecomarket.backend.dto.CategoriaDtos.CategoriaRequest;
import com.ecomarket.backend.dto.CategoriaDtos.CategoriaResponse;
import com.ecomarket.backend.exception.ConflictoException;
import com.ecomarket.backend.exception.RecursoNoEncontradoException;
import com.ecomarket.backend.model.Categoria;
import com.ecomarket.backend.repository.CategoriaRepository;
import com.ecomarket.backend.repository.ProductoRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;

    public List<CategoriaResponse> listar() {
        return categoriaRepository.findAll().stream().map(CategoriaResponse::de).toList();
    }

    public CategoriaResponse obtener(String id) {
        return CategoriaResponse.de(buscar(id));
    }

    public CategoriaResponse crear(CategoriaRequest request) {
        if (categoriaRepository.existsBySlug(request.slug())) {
            throw new ConflictoException("Ya existe una categoría con el slug '" + request.slug() + "'");
        }
        Categoria categoria = Categoria.builder().nombre(request.nombre().trim()).slug(request.slug()).build();
        return CategoriaResponse.de(categoriaRepository.save(categoria));
    }

    public CategoriaResponse actualizar(String id, CategoriaRequest request) {
        Categoria categoria = buscar(id);
        categoriaRepository.findBySlug(request.slug())
                .filter(otra -> !otra.getId().equals(id))
                .ifPresent(otra -> {
                    throw new ConflictoException("Ya existe una categoría con el slug '" + request.slug() + "'");
                });
        categoria.setNombre(request.nombre().trim());
        categoria.setSlug(request.slug());
        return CategoriaResponse.de(categoriaRepository.save(categoria));
    }

    /** No se puede borrar una categoría que todavía tiene productos. */
    public void eliminar(String id) {
        Categoria categoria = buscar(id);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new ConflictoException("No se puede eliminar la categoría '" + categoria.getNombre()
                    + "' porque tiene productos asociados");
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria buscar(String id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Categoría", id));
    }
}
