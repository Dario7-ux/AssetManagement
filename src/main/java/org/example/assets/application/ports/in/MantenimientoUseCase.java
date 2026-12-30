package org.example.assets.application.ports.in;

import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.domain.models.TipoMantenimiento;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface MantenimientoUseCase {
    Mono<Mantenimiento> reportar(Long activoId, Long empleadoId, Long usuarioId,
                                 TipoMantenimiento tipo, String descripcion);
    Mono<Mantenimiento> actualizarEstado(Long id, EstadoMantenimiento estado, Long usuarioId);
    Mono<Mantenimiento> buscarPorId(Long id);
    Flux<Mantenimiento> listarTodos();
    Flux<Mantenimiento> listarPorEmpleado(Long empleadoId);
}
