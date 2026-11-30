package com.ecomarket.backend.repository;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecomarket.backend.model.Categoria;

public interface CategoriaRepository extends MongoRepository<Categoria, String> {

    Optional<Categoria> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
