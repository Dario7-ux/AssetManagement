package org.example.assets.application.services;

import org.example.assets.application.ports.in.EmpleadoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.EstadoAsignacion;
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
            throw new ReglaNegocioException("La cédula ya está registrada");
        });
        empleado.setDepartamento(departamentoOut.buscarPorId(empleado.getDepartamentoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado")));
        empleado.setCedula(empleado.getCedula().trim());
        return empleadoOut.guardar(empleado);
    }

    @Override
    public Empleado actualizar(Long id, Empleado empleado) {
        Empleado anterior = buscarPorId(id);
        validar(empleado);
        empleadoOut.buscarPorCedula(empleado.getCedula().trim()).filter(e -> !e.getId().equals(id))
                .ifPresent(e -> { throw new ReglaNegocioException("La cédula ya está registrada"); });
        anterior.validarCambios(empleado, tieneActivosAsignados(id));
        empleado.setCedula(empleado.getCedula().trim());
        empleado.setId(id);
        empleado.setDepartamento(departamentoOut.buscarPorId(empleado.getDepartamentoId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Departamento no encontrado")));
        return empleadoOut.guardar(empleado);
    }

    private void validar(Empleado empleado) {
        if (empleado == null) throw new DatoInvalidoException("El empleado es obligatorio");
        empleado.validar();
    }

    private boolean tieneActivosAsignados(Long empleadoId) {
        return asignacionOut.listarPorEmpleadoId(empleadoId).stream()
                .anyMatch(a -> a.getEstadoAsignacion() == EstadoAsignacion.ACTIVA);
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
        Empleado empleado = buscarPorId(id);
        empleado.validarEliminacion(usuarioOut.existePorEmpleadoId(id),
                !asignacionOut.listarPorEmpleadoId(id).isEmpty() || mantenimientoOut.existePorEmpleado(id));
        empleadoOut.eliminar(id);
    }
}
