package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Empleado;

import java.util.List;
import java.util.Optional;

public interface EmpleadoOut {
    Empleado guardar(Empleado empleado);
    Optional<Empleado> buscarPorId(Long id);
    Optional<Empleado> buscarPorCedula(String cedula);
    boolean existePorId(Long id);
    List<Empleado> listarActivos();
    void eliminar(Long id);
    boolean existePorDepartamento(Long departamentoId);
}
