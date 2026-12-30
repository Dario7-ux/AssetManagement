package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.EstadoActivo;
import reactor.core.publisher.Mono;

import java.util.List;

public interface GestionarActivoUseCase {

    Activo buscarPorId(Long id);

    Mono<Activo> actualizar(Long id, Activo cambios);

    List<Activo> listarAsignadosAEmpleado(Long empleadoId);

    boolean estaAsignadoAEmpleado(Long activoId, Long empleadoId);

    List<Activo> listarTodos();

    List<Activo> listarPorEstado(EstadoActivo estado);

    Activo cambiarEstado(Long activoId, EstadoActivo nuevoEstado);

    void eliminar(Long id);
}
