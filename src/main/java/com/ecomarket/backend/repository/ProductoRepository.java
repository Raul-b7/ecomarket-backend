package com.ecomarket.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecomarket.backend.model.Producto;

public interface ProductoRepository extends MongoRepository<Producto, String> {

    Optional<Producto> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Producto> findByCategoriaId(String categoriaId);

    /** Sirve para impedir borrar una categoría que todavía tiene productos. */
    boolean existsByCategoriaId(String categoriaId);
}
