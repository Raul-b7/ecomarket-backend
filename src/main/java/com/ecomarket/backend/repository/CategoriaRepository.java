package com.ecomarket.backend.repository;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecomarket.backend.model.Categoria;

public interface CategoriaRepository extends MongoRepository<Categoria, String> {

    boolean existsByNombreIgnoreCase(String nombre);
}
