package org.example.assets.application.services;

import org.example.assets.domain.exception.AsignacionNoEncontradaException;
import org.example.assets.domain.exception.UsuarioNoEncontradoException;
import org.example.assets.domain.exception.ActivoNoEncontradoException;
import org.example.assets.domain.exception.EmpleadoNoEncontradoException;
import org.example.assets.application.ports.in.AsignarActivoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.ActivoYaAsignadoException;
import org.example.assets.domain.exception.reglas.AsignacionConMantenimientoPendienteException;
import org.example.assets.domain.exception.reglas.AsignacionFinalizadaException;
import org.example.assets.domain.exception.reglas.RolNoPuedeAsignarException;
import org.example.assets.domain.models.*;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;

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
    public Mono<Asignacion> asignar(Long activoId, Long empleadoId, Long gestorId, LocalDate fechaAsignacion,
                                    boolean prestamo, LocalDate fechaLimiteDevolucion, String observaciones) {
        if (activoId == null || empleadoId == null || gestorId == null) {
            return Mono.error(new DatoInvalidoException("Activo, empleado y gestor autenticado son obligatorios"));
        }
        return buscarActivoSinAsignar(activoId)
                .flatMap(activo -> empleados.buscarPorId(empleadoId)
                        .switchIfEmpty(Mono.error(() -> new EmpleadoNoEncontradoException("Empleado no encontrado")))
                        .flatMap(empleado -> buscarGestor(gestorId)
                                .flatMap(gestor -> validarSinMantenimiento(activoId)
                                        .then(Mono.defer(() -> validarPresupuesto(empleado, activo)))
                                        .then(Mono.fromSupplier(() -> Asignacion.nueva(activo, empleado, gestor,
                                                fechaAsignacion, prestamo, fechaLimiteDevolucion, observaciones))))))
                .flatMap(this::guardarYActualizarConsumo)
                .flatMap(guardada -> notificaciones.enviarNotificacionAsignacion(guardada).thenReturn(guardada));
    }

    @Override
    @Transactional
    public Mono<Asignacion> devolver(Long asignacionId, LocalDate fechaDevolucion, String observacionesDevolucion) {
        return asignaciones.buscarPorIdConBloqueo(asignacionId)
                .switchIfEmpty(Mono.error(() -> new AsignacionNoEncontradaException("Asignación no encontrada")))
                .filter(asignacion -> asignacion.getEstadoAsignacion() == EstadoAsignacion.ACTIVA)
                .switchIfEmpty(Mono.error(() -> new AsignacionFinalizadaException("La asignación ya está finalizada")))
                .flatMap(asignacion -> activos.buscarPorIdConBloqueo(asignacion.getActivo().getId())
                        .switchIfEmpty(Mono.error(() -> new ActivoNoEncontradoException("Activo de la asignación no encontrado")))
                        .doOnNext(asignacion::setActivo)
                        .flatMap(activo -> mantenimientos.existeNoResueltoPorActivo(activo.getId()))
                        .doOnNext(mantenimientoPendiente -> asignacion.registrarDevolucion(
                                fechaDevolucion, observacionesDevolucion, mantenimientoPendiente))
                        .thenReturn(asignacion))
                .flatMap(this::guardarYActualizarConsumo)
                .flatMap(guardada -> notificaciones.enviarNotificacionDevolucion(guardada).thenReturn(guardada));
    }

    /** Bloquea el activo hasta el fin de la transacción para que no se asigne dos veces a la vez. */
    private Mono<Activo> buscarActivoSinAsignar(Long activoId) {
        return activos.buscarPorIdConBloqueo(activoId)
                .switchIfEmpty(Mono.error(() -> new ActivoNoEncontradoException("Activo no encontrado")))
                .flatMap(activo -> asignaciones.buscarActivaPorActivoId(activoId)
                        .flatMap(activa -> Mono.<Activo>error(
                                new ActivoYaAsignadoException("El activo ya tiene una asignación activa")))
                        .defaultIfEmpty(activo));
    }

    private Mono<Usuario> buscarGestor(Long gestorId) {
        return usuarios.buscarPorId(gestorId)
                .switchIfEmpty(Mono.error(() -> new UsuarioNoEncontradoException("Gestor autenticado no encontrado")))
                .filter(gestor -> gestor.getRol() == Rol.GESTOR || gestor.getRol() == Rol.ADMIN)
                .switchIfEmpty(Mono.error(() ->
                        new RolNoPuedeAsignarException("Solo GESTOR o ADMIN pueden asignar activos")));
    }

    private Mono<Void> validarSinMantenimiento(Long activoId) {
        return mantenimientos.existeNoResueltoPorActivo(activoId)
                .filter(Boolean::booleanValue)
                .flatMap(pendiente -> Mono.error(
                        new AsignacionConMantenimientoPendienteException("No se puede asignar un activo con mantenimiento pendiente")));
    }

    /**
     * El costo de los activos asignados a los empleados de un departamento no puede
     * superar su presupuesto maximo. El consumo se calcula con las asignaciones activas.
     */
    private Mono<Void> validarPresupuesto(Empleado empleado, Activo activo) {
        return departamentoDe(empleado)
                .filter(d -> d.getPresupuestoMaximo() != null && d.getPresupuestoMaximo().signum() > 0)
                .flatMap(departamento -> asignaciones.sumarCostoActivasPorDepartamento(departamento.getId())
                        .doOnNext(consumo -> departamento.validarPresupuestoDisponible(
                                consumo, activo.getCostoAdquisicion())))
                .then();
    }

    private Mono<Asignacion> guardarYActualizarConsumo(Asignacion asignacion) {
        return activos.guardar(asignacion.getActivo())
                .then(Mono.defer(() -> asignaciones.guardar(asignacion)))
                .flatMap(guardada -> actualizarConsumo(asignacion.getEmpleado()).thenReturn(guardada));
    }

    private Mono<Departamento> actualizarConsumo(Empleado empleado) {
        return departamentoDe(empleado)
                .flatMap(departamento -> asignaciones.sumarCostoActivasPorDepartamento(departamento.getId())
                        .flatMap(consumo -> {
                            departamento.setValorActualActivos(consumo);
                            return departamentos.guardar(departamento);
                        }));
    }

    /** Bloquea el departamento: dos asignaciones a la vez no pueden gastar el mismo presupuesto. */
    private Mono<Departamento> departamentoDe(Empleado empleado) {
        return empleado == null
                ? Mono.empty()
                : Mono.justOrEmpty(empleado.getDepartamentoId()).flatMap(departamentos::buscarPorIdConBloqueo);
    }

    @Override
    public Flux<Asignacion> listarTodas() {
        return asignaciones.listarTodas();
    }

    @Override
    public Flux<Asignacion> listarPorActivo(Long activoId) {
        if (activoId == null) return Flux.error(new DatoInvalidoException("El id del activo es obligatorio"));
        return asignaciones.listarPorActivoId(activoId);
    }

    @Override
    public Flux<Asignacion> listarPorEmpleado(Long empleadoId) {
        if (empleadoId == null) return Flux.error(new DatoInvalidoException("El id del empleado es obligatorio"));
        return asignaciones.listarPorEmpleadoId(empleadoId);
    }
}
