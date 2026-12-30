package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.EstadoActivo;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface GestionarActivoUseCase {

    Mono<Activo> buscarPorId(Long id);

    Mono<Activo> actualizar(Long id, Activo cambios);

    Flux<Activo> listarAsignadosAEmpleado(Long empleadoId);

    Mono<Boolean> estaAsignadoAEmpleado(Long activoId, Long empleadoId);

    Flux<Activo> listarTodos();

    Flux<Activo> listarPorEstado(EstadoActivo estado);

    Mono<Activo> cambiarEstado(Long activoId, EstadoActivo nuevoEstado);

    Mono<Void> eliminar(Long id);
}
