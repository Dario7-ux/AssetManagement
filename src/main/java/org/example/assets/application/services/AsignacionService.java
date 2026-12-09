package org.example.assets.application.services;

import org.example.assets.application.ports.in.AsignarActivoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.*;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public class AsignacionService implements AsignarActivoUseCase {
    private final AsignacionRepositoryPort asignaciones;
    private final ActivoRepositoryPort activos;
    private final EmpleadoOut empleados;
    private final UsuarioOut usuarios;
    private final MantenimientoRepositoryPort mantenimientos;
    private final NotificacionPort notificaciones;
    private final DepartamentoRepositoryPort departamentos;

    public AsignacionService(AsignacionRepositoryPort asignaciones, ActivoRepositoryPort activos,
                             EmpleadoOut empleados, UsuarioOut usuarios,
                             MantenimientoRepositoryPort mantenimientos, NotificacionPort notificaciones,
                             DepartamentoRepositoryPort departamentos) {
        this.asignaciones = asignaciones;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
        this.mantenimientos = mantenimientos;
        this.notificaciones = notificaciones;
        this.departamentos = departamentos;
    }

    @Override
    @Transactional
    public Asignacion asignar(Long activoId, Long empleadoId, Long gestorId, LocalDate fechaAsignacion,
                              boolean prestamo, LocalDate fechaLimiteDevolucion, String observaciones) {
        if (activoId == null || empleadoId == null || gestorId == null) {
            throw new DatoInvalidoException("Activo, empleado y gestor autenticado son obligatorios");
        }
        Activo activo = activos.buscarPorIdConBloqueo(activoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Activo no encontrado"));
        if (asignaciones.buscarActivaPorActivoId(activoId).isPresent()) {
            throw new ReglaNegocioException("El activo ya tiene una asignacion activa");
        }
        Empleado empleado = empleados.buscarPorId(empleadoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Empleado no encontrado"));
        Usuario gestor = usuarios.buscarPorId(gestorId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Gestor autenticado no encontrado"));
        if (gestor.getRol() != Rol.GESTOR && gestor.getRol() != Rol.ADMIN) {
            throw new ReglaNegocioException("Solo GESTOR o ADMIN pueden asignar activos");
        }
        if (mantenimientos.existeNoResueltoPorActivo(activoId)) {
            throw new ReglaNegocioException("No se puede asignar un activo con mantenimiento pendiente");
        }
        Departamento departamento = departamentoDe(empleado);
        validarPresupuesto(departamento, activo);

        Asignacion nueva = Asignacion.nueva(activo, empleado, gestor, fechaAsignacion,
                prestamo, fechaLimiteDevolucion, observaciones);
        activos.guardar(activo);
        Asignacion guardada = asignaciones.guardar(nueva);
        actualizarConsumo(departamento);
        if (notificaciones != null) notificaciones.enviarNotificacionAsignacion(guardada);
        return guardada;
    }

    @Override
    @Transactional
    public Asignacion devolver(Long asignacionId, LocalDate fechaDevolucion, String observacionesDevolucion) {
        Asignacion asignacion = asignaciones.buscarPorIdConBloqueo(asignacionId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Asignacion no encontrada"));
        if (asignacion.getEstadoAsignacion() != EstadoAsignacion.ACTIVA) {
            throw new ReglaNegocioException("La asignacion ya esta finalizada");
        }
        Activo activo = activos.buscarPorIdConBloqueo(asignacion.getActivo().getId())
                .orElseThrow(() -> new RecursoNoEncontradoException("Activo de la asignacion no encontrado"));
        asignacion.setActivo(activo);
        boolean mantenimientoPendiente = mantenimientos.existeNoResueltoPorActivo(activo.getId());
        asignacion.registrarDevolucion(fechaDevolucion, observacionesDevolucion, mantenimientoPendiente);
        activos.guardar(activo);
        Asignacion actualizada = asignaciones.guardar(asignacion);
        actualizarConsumo(departamentoDe(asignacion.getEmpleado()));
        if (notificaciones != null) notificaciones.enviarNotificacionDevolucion(actualizada);
        return actualizada;
    }

    /**
     * El costo de los activos asignados a los empleados de un departamento no puede
     * superar su presupuesto maximo. El consumo se calcula con las asignaciones activas.
     */
    private void validarPresupuesto(Departamento departamento, Activo activo) {
        if (departamento == null || departamento.getPresupuestoMaximo() == null
                || departamento.getPresupuestoMaximo().signum() <= 0) {
            return;
        }
        BigDecimal costo = activo.getCostoAdquisicion() != null ? activo.getCostoAdquisicion() : BigDecimal.ZERO;
        BigDecimal consumido = asignaciones.sumarCostoActivasPorDepartamento(departamento.getId());
        BigDecimal disponible = departamento.getPresupuestoMaximo().subtract(consumido).max(BigDecimal.ZERO);
        if (costo.compareTo(disponible) > 0) {
            throw new ReglaNegocioException(String.format(
                    "El departamento %s no tiene presupuesto suficiente: disponible %s USD, costo del activo %s USD",
                    departamento.getNombre(), dinero(disponible), dinero(costo)));
        }
    }

    private void actualizarConsumo(Departamento departamento) {
        if (departamento == null || departamento.getId() == null) return;
        departamento.setValorActualActivos(asignaciones.sumarCostoActivasPorDepartamento(departamento.getId()));
        departamentos.guardar(departamento);
    }

    private Departamento departamentoDe(Empleado empleado) {
        if (empleado == null || departamentos == null) return null;
        Long id = empleado.getDepartamentoId() != null ? empleado.getDepartamentoId()
                : (empleado.getDepartamento() != null ? empleado.getDepartamento().getId() : null);
        return id == null ? null : departamentos.buscarPorId(id).orElse(null);
    }

    private static String dinero(BigDecimal valor) {
        return valor.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }

    public List<Asignacion> listarTodas() { return asignaciones.listarTodas(); }

    public List<Asignacion> listarPorActivo(Long activoId) {
        if (activoId == null) throw new DatoInvalidoException("El id del activo es obligatorio");
        return asignaciones.listarPorActivoId(activoId);
    }

    public List<Asignacion> listarPorEmpleado(Long empleadoId) {
        if (empleadoId == null) throw new DatoInvalidoException("El id del empleado es obligatorio");
        return asignaciones.listarPorEmpleadoId(empleadoId);
    }
}
