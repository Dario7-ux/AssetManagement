package org.example.assets.infraestructure.repository;

import org.springframework.data.r2dbc.repository.Query;
import org.example.assets.infraestructure.entities.DepartamentoEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DepartamentoRepository extends ReactiveCrudRepository<DepartamentoEntity, Long> {

    Mono<DepartamentoEntity> findByCodigo(String codigo);

    Mono<DepartamentoEntity> findByNombre(String nombre);

    Flux<DepartamentoEntity> findAllByOrderByIdDesc();

    @Query("SELECT * FROM departamentos WHERE id = :id FOR UPDATE")
    Mono<DepartamentoEntity> findByIdForUpdate(Long id);
}
