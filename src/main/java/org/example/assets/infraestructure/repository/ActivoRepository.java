package org.example.assets.infraestructure.repository;

import org.example.assets.domain.models.EstadoActivo;
import org.example.assets.infraestructure.entities.ActivoEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ActivoRepository extends ReactiveCrudRepository<ActivoEntity, Long> {

    Mono<ActivoEntity> findByCodigoInventario(String codigoInventario);

    Mono<ActivoEntity> findByNumeroSerie(String numeroSerie);

    Flux<ActivoEntity> findAllByOrderByIdDesc();

    Flux<ActivoEntity> findByEstadoOrderByIdDesc(EstadoActivo estado);

    Mono<Boolean> existsByCategoriaId(Long categoriaId);

    @Query("SELECT * FROM activos WHERE id = :id FOR UPDATE")
    Mono<ActivoEntity> findByIdForUpdate(Long id);
}
