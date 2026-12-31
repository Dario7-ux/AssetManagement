package org.example.assets.infraestructure.repository;

import org.example.assets.infraestructure.entities.EmpleadoEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface EmpleadoRepository extends ReactiveCrudRepository<EmpleadoEntity, Long> {

    Flux<EmpleadoEntity> findByActivoTrueOrderByIdDesc();

    Flux<EmpleadoEntity> findAllByOrderByIdDesc();

    Mono<EmpleadoEntity> findByCedula(String cedula);

    Mono<Boolean> existsByDepartamentoId(Long departamentoId);
}
