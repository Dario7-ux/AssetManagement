package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Empleado;

import java.util.List;

public interface EmpleadoUseCase {
    Empleado registrar(Empleado empleado);
    Empleado actualizar(Long id, Empleado empleado);
    Empleado buscarPorId(Long id);
    List<Empleado> listarActivos();
    void eliminar(Long id);
}
