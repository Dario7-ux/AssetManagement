package org.example.assets.infraestructure.repository;

import org.example.assets.infraestructure.entities.CategoriaEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface CategoriaRepository extends ReactiveCrudRepository<CategoriaEntity, Long> {

    Mono<CategoriaEntity> findByCodigo(String codigo);

    Mono<CategoriaEntity> findByNombre(String nombre);

    Flux<CategoriaEntity> findAllByOrderByIdDesc();
}
