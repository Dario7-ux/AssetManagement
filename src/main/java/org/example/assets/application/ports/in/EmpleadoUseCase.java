package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Empleado;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface EmpleadoUseCase {
    Mono<Empleado> registrar(Empleado empleado);
    Mono<Empleado> actualizar(Long id, Empleado empleado);
    Mono<Empleado> buscarPorId(Long id);
    Flux<Empleado> listarActivos();

    /** Incluye a los empleados desactivados. */
    Flux<Empleado> listarTodos();
    Mono<Void> eliminar(Long id);
}
