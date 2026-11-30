package com.ecomarket.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.ecomarket.backend.model.Boleta;

public interface BoletaRepository extends MongoRepository<Boleta, String> {

    /** Historial de compras de un usuario, de la más reciente a la más antigua. */
    List<Boleta> findByUsuarioIdOrderByFechaDesc(String usuarioId);

    /** Última boleta emitida (sirve para calcular el siguiente número correlativo). */
    Optional<Boleta> findTopByOrderByNumeroDesc();
}
