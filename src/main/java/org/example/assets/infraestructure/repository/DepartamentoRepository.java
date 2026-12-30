package org.example.assets.infraestructure.repository;

import org.example.assets.infraestructure.entities.DepartamentoEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DepartamentoRepository extends ReactiveCrudRepository<DepartamentoEntity, Long> {

    Mono<DepartamentoEntity> findByCodigo(String codigo);

    Mono<DepartamentoEntity> findByNombre(String nombre);

    Flux<DepartamentoEntity> findAllByOrderByIdDesc();
}
