package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Empleado;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface EmpleadoOut {
    Mono<Empleado> guardar(Empleado empleado);
    Mono<Empleado> buscarPorId(Long id);
    Mono<Empleado> buscarPorCedula(String cedula);
    Mono<Boolean> existePorId(Long id);
    Flux<Empleado> listarActivos();
    Flux<Empleado> listarTodos();
    Mono<Void> eliminar(Long id);
    Mono<Boolean> existePorDepartamento(Long departamentoId);
}
