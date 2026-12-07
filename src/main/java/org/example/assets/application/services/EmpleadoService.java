package org.example.assets.application.services;

import org.example.assets.application.ports.in.EmpleadoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Empleado;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class EmpleadoService implements EmpleadoUseCase {
    private final EmpleadoOut empleadoOut;
    private final DepartamentoRepositoryPort departamentoOut;
    private final UsuarioOut usuarioOut;
    private final AsignacionRepositoryPort asignacionOut;
    private final MantenimientoRepositoryPort mantenimientoOut;

    public EmpleadoService(EmpleadoOut empleadoOut, DepartamentoRepositoryPort departamentoOut,
                           UsuarioOut usuarioOut, AsignacionRepositoryPort asignacionOut,
                           MantenimientoRepositoryPort mantenimientoOut) {
        this.empleadoOut = empleadoOut;
        this.departamentoOut = departamentoOut;
        this.usuarioOut = usuarioOut;
        this.asignacionOut = asignacionOut;
        this.mantenimientoOut = mantenimientoOut;
    }

    @Override
    public Empleado registrar(Empleado empleado) {
        validar(empleado);
        empleadoOut.buscarPorCedula(empleado.getCedula().trim()).ifPresent(e -> {
            throw new ReglaNegocioException("La cedula ya esta registrada");
        });
        empleado.setDepartamento(departamentoOut.buscarPorId(empleado.getDepartamentoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado")));
        empleado.setCedula(empleado.getCedula().trim());
        return empleadoOut.guardar(empleado);
    }

    @Override
    public Empleado actualizar(Long id, Empleado empleado) {
        buscarPorId(id);
        validar(empleado);
        empleadoOut.buscarPorCedula(empleado.getCedula().trim()).filter(e -> !e.getId().equals(id))
                .ifPresent(e -> { throw new ReglaNegocioException("La cedula ya esta registrada"); });
        empleado.setId(id);
        empleado.setDepartamento(departamentoOut.buscarPorId(empleado.getDepartamentoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado")));
        return empleadoOut.guardar(empleado);
    }

    private void validar(Empleado empleado) {
        if (empleado == null || empleado.getCedula() == null || empleado.getCedula().isBlank()
                || empleado.getNombres() == null || empleado.getNombres().isBlank()
                || empleado.getApellidos() == null || empleado.getApellidos().isBlank()
                || empleado.getDepartamentoId() == null) {
            throw new DatoInvalidoException("Cedula, nombres, apellidos y departamento son obligatorios");
        }
    }

    @Override
    public Empleado buscarPorId(Long id) {
        if (id == null) throw new DatoInvalidoException("El id del empleado es obligatorio");
        return empleadoOut.buscarPorId(id).orElseThrow(() -> new RecursoNoEncontradoException("Empleado no encontrado"));
    }

    @Override
    public List<Empleado> listarActivos() {
        return empleadoOut.listarActivos();
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        buscarPorId(id);
        if (usuarioOut.existePorEmpleadoId(id) || !asignacionOut.listarPorEmpleadoId(id).isEmpty()
                || mantenimientoOut.existePorEmpleado(id)) {
            throw new ReglaNegocioException("No se puede eliminar un empleado con cuenta, asignaciones o mantenimientos");
        }
        empleadoOut.eliminar(id);
    }
}
