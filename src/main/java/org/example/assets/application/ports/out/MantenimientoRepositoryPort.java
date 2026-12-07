package org.example.assets.application.ports.out;

import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.domain.models.Mantenimiento;

import java.util.List;
import java.util.Optional;

public interface MantenimientoRepositoryPort {
    Mantenimiento guardar(Mantenimiento mantenimiento);
    Optional<Mantenimiento> buscarPorId(Long id);
    List<Mantenimiento> listarTodos();
    List<Mantenimiento> listarPorEmpleado(Long empleadoId);
    boolean existeNoResueltoPorActivo(Long activoId);
    boolean existePorActivo(Long activoId);
    boolean existePorEmpleado(Long empleadoId);
    boolean existePorUsuario(Long usuarioId);
}
