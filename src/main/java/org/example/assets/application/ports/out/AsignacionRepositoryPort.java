package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Asignacion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface AsignacionRepositoryPort {

    Mono<Asignacion> guardar(Asignacion asignacion);

    Mono<Asignacion> buscarPorId(Long id);

    Mono<Asignacion> buscarPorIdConBloqueo(Long id);

    Mono<Asignacion> buscarActivaPorActivoId(Long activoId);

    Mono<Boolean> existePorActivo(Long activoId);

    Mono<Boolean> existePorGestor(Long gestorId);

    Flux<Asignacion> listarTodas();

    Flux<Asignacion> listarPorActivoId(Long activoId);

    Flux<Asignacion> listarPorEmpleadoId(Long empleadoId);

    /** Suma el costo de los activos con asignacion ACTIVA a empleados del departamento. */
    Mono<BigDecimal> sumarCostoActivasPorDepartamento(Long departamentoId);
}
