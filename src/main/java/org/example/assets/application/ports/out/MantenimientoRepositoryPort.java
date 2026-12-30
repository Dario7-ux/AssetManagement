package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Mantenimiento;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface MantenimientoRepositoryPort {
    Mono<Mantenimiento> guardar(Mantenimiento mantenimiento);
    Mono<Mantenimiento> buscarPorId(Long id);
    Flux<Mantenimiento> listarTodos();
    Flux<Mantenimiento> listarPorEmpleado(Long empleadoId);
    Mono<Boolean> existeNoResueltoPorActivo(Long activoId);
    Mono<Boolean> existePorActivo(Long activoId);
    Mono<Boolean> existePorEmpleado(Long empleadoId);
    Mono<Boolean> existePorUsuario(Long usuarioId);
}
