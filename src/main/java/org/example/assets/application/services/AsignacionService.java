package org.example.assets.application.services;

import org.example.assets.application.ports.in.AsignarActivoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.*;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

public class AsignacionService implements AsignarActivoUseCase {
    private final AsignacionRepositoryPort asignaciones;
    private final ActivoRepositoryPort activos;
    private final EmpleadoOut empleados;
    private final UsuarioOut usuarios;
    private final MantenimientoRepositoryPort mantenimientos;
    private final NotificacionPort notificaciones;

    public AsignacionService(AsignacionRepositoryPort asignaciones, ActivoRepositoryPort activos,
                             EmpleadoOut empleados, UsuarioOut usuarios,
                             MantenimientoRepositoryPort mantenimientos, NotificacionPort notificaciones) {
        this.asignaciones = asignaciones;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
        this.mantenimientos = mantenimientos;
        this.notificaciones = notificaciones;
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

        Asignacion nueva = Asignacion.nueva(activo, empleado, gestor, fechaAsignacion,
                prestamo, fechaLimiteDevolucion, observaciones);
        activos.guardar(activo);
        Asignacion guardada = asignaciones.guardar(nueva);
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
        if (notificaciones != null) notificaciones.enviarNotificacionDevolucion(actualizada);
        return actualizada;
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
