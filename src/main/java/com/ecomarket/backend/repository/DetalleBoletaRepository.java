package com.ecomarket.backend.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecomarket.backend.model.DetalleBoleta;

public interface DetalleBoletaRepository extends MongoRepository<DetalleBoleta, String> {

    List<DetalleBoleta> findByBoletaId(String boletaId);

    void deleteByBoletaId(String boletaId);
}
