package org.example.assets.application.ports.in;

import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.domain.models.TipoMantenimiento;

import java.util.List;

public interface MantenimientoUseCase {
    Mantenimiento reportar(Long activoId, Long empleadoId, Long usuarioId,
                           TipoMantenimiento tipo, String descripcion);
    Mantenimiento actualizarEstado(Long id, EstadoMantenimiento estado, Long usuarioId);
    Mantenimiento buscarPorId(Long id);
    List<Mantenimiento> listarTodos();
    List<Mantenimiento> listarPorEmpleado(Long empleadoId);
}
