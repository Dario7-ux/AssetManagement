package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Asignacion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;

public interface AsignarActivoUseCase {

    Mono<Asignacion> asignar(Long activoId, Long empleadoId, Long gestorId, LocalDate fechaAsignacion,
                             boolean prestamo, LocalDate fechaLimiteDevolucion, String observaciones);

    Mono<Asignacion> devolver(Long asignacionId, LocalDate fechaDevolucion, String observacionesDevolucion);

    Flux<Asignacion> listarTodas();

    Flux<Asignacion> listarPorActivo(Long activoId);

    Flux<Asignacion> listarPorEmpleado(Long empleadoId);
}
