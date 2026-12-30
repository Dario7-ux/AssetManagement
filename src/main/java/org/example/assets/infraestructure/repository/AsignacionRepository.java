package org.example.assets.infraestructure.repository;

import org.example.assets.domain.models.EstadoAsignacion;
import org.example.assets.infraestructure.entities.AsignacionEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface AsignacionRepository extends ReactiveCrudRepository<AsignacionEntity, Long> {

    Mono<AsignacionEntity> findByActivoIdAndEstadoAsignacion(Long activoId, EstadoAsignacion estado);

    @Query("SELECT * FROM asignaciones WHERE id = :id FOR UPDATE")
    Mono<AsignacionEntity> findByIdForUpdate(Long id);

    Mono<Boolean> existsByActivoId(Long activoId);

    Mono<Boolean> existsByGestorId(Long gestorId);

    Flux<AsignacionEntity> findAllByOrderByIdDesc();

    Flux<AsignacionEntity> findByActivoIdOrderByIdDesc(Long activoId);

    Flux<AsignacionEntity> findByEmpleadoIdOrderByIdDesc(Long empleadoId);

    @Query("""
            SELECT COALESCE(SUM(ac.costo_adquisicion), 0)
            FROM asignaciones a
            JOIN activos ac ON ac.id = a.activo_id
            JOIN empleados e ON e.id = a.empleado_id
            WHERE e.departamento_id = :departamentoId
              AND a.estado_asignacion = 'ACTIVA'
            """)
    Mono<BigDecimal> sumarCostoActivasPorDepartamento(Long departamentoId);
}
