package org.example.assets.infraestructure.repository;

import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.infraestructure.entities.MantenimientoEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface MantenimientoRepository extends ReactiveCrudRepository<MantenimientoEntity, Long> {

    Flux<MantenimientoEntity> findAllByOrderByIdDesc();

    Flux<MantenimientoEntity> findByEmpleadoIdOrderByIdDesc(Long empleadoId);

    Mono<Boolean> existsByActivoIdAndEstadoNot(Long activoId, EstadoMantenimiento estado);

    Mono<Boolean> existsByActivoId(Long activoId);

    Mono<Boolean> existsByEmpleadoId(Long empleadoId);

    Mono<Boolean> existsByUsuarioId(Long usuarioId);
}
