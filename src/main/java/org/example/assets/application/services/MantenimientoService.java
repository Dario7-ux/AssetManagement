package org.example.assets.application.services;

import org.example.assets.domain.exception.ActivoNoEncontradoException;
import org.example.assets.domain.exception.MantenimientoNoEncontradoException;
import org.example.assets.domain.exception.UsuarioNoEncontradoException;
import org.example.assets.domain.exception.EmpleadoNoEncontradoException;
import org.example.assets.application.ports.in.MantenimientoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.models.*;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class MantenimientoService implements MantenimientoUseCase {
    private final MantenimientoRepositoryPort mantenimientos;
    private final ActivoRepositoryPort activos;
    private final EmpleadoOut empleados;
    private final UsuarioOut usuarios;
    private final AsignacionRepositoryPort asignaciones;

    public MantenimientoService(MantenimientoRepositoryPort mantenimientos, ActivoRepositoryPort activos,
                                EmpleadoOut empleados, UsuarioOut usuarios,
                                AsignacionRepositoryPort asignaciones) {
        this.mantenimientos = mantenimientos;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
        this.asignaciones = asignaciones;
    }

    @Override
    @Transactional
    public Mono<Mantenimiento> reportar(Long activoId, Long empleadoId, Long usuarioId,
                                        TipoMantenimiento tipo, String descripcion) {
        if (activoId == null || empleadoId == null) {
            return Mono.error(new DatoInvalidoException("Activo y empleado reportante son obligatorios"));
        }
        return activos.buscarPorIdConBloqueo(activoId)
                .switchIfEmpty(Mono.error(() -> new ActivoNoEncontradoException("Activo no encontrado")))
                .flatMap(activo -> empleados.buscarPorId(empleadoId)
                        .switchIfEmpty(Mono.error(() -> new EmpleadoNoEncontradoException("Empleado no encontrado")))
                        .flatMap(empleado -> validarReportante(activoId, empleadoId)
                                .then(Mono.defer(() -> mantenimientos.existeNoResueltoPorActivo(activoId)))
                                .doOnNext(Mantenimiento::validarSinReporteAbierto)
                                .then(Mono.fromSupplier(() ->
                                        Mantenimiento.reportar(activo, empleado, tipo, descripcion)))))
                .flatMap(mantenimiento -> asociarUsuario(mantenimiento, usuarioId))
                .flatMap(mantenimiento -> {
                    mantenimiento.getActivo().pasarAMantenimiento();
                    return activos.guardar(mantenimiento.getActivo())
                            .then(Mono.defer(() -> mantenimientos.guardar(mantenimiento)));
                });
    }

    private Mono<Void> validarReportante(Long activoId, Long empleadoId) {
        return asignaciones.buscarActivaPorActivoId(activoId)
                .doOnNext(asignacion -> Mantenimiento.validarReportante(empleadoId,
                        asignacion.getEmpleado() != null ? asignacion.getEmpleado().getId() : -1L))
                .then();
    }

    private Mono<Mantenimiento> asociarUsuario(Mantenimiento mantenimiento, Long usuarioId) {
        if (usuarioId == null) return Mono.just(mantenimiento);
        return buscarUsuario(usuarioId)
                .doOnNext(mantenimiento::setUsuario)
                .thenReturn(mantenimiento);
    }

    @Override
    @Transactional
    public Mono<Mantenimiento> actualizarEstado(Long id, EstadoMantenimiento nuevoEstado, Long usuarioId) {
        if (nuevoEstado == null) return Mono.error(new DatoInvalidoException("El nuevo estado es obligatorio"));
        return buscarPorId(id)
                .flatMap(mantenimiento -> buscarUsuario(usuarioId)
                        .doOnNext(gestor -> mantenimiento.cambiarEstado(nuevoEstado, gestor))
                        .then(Mono.defer(() -> mantenimientos.guardar(mantenimiento))))
                .flatMap(actualizado -> nuevoEstado == EstadoMantenimiento.RESUELTO
                        ? habilitarActivo(actualizado)
                        : Mono.just(actualizado));
    }

    /** Al resolver el último mantenimiento pendiente, el activo vuelve a ASIGNADO o DISPONIBLE. */
    private Mono<Mantenimiento> habilitarActivo(Mantenimiento mantenimiento) {
        Long activoId = mantenimiento.getActivo().getId();
        return mantenimientos.existeNoResueltoPorActivo(activoId)
                .filter(pendiente -> !pendiente)
                .flatMap(sinPendientes -> activos.buscarPorIdConBloqueo(activoId)
                        .switchIfEmpty(Mono.error(() -> new ActivoNoEncontradoException("Activo no encontrado"))))
                .filter(activo -> activo.getEstado() != EstadoActivo.DE_BAJA)
                .flatMap(activo -> asignaciones.buscarActivaPorActivoId(activoId).hasElement()
                        .flatMap(asignado -> {
                            if (asignado) activo.setEstado(EstadoActivo.ASIGNADO);
                            else activo.liberarDeAsignacion();
                            return activos.guardar(activo);
                        }))
                .thenReturn(mantenimiento);
    }

    private Mono<Usuario> buscarUsuario(Long usuarioId) {
        return usuarios.buscarPorId(usuarioId)
                .switchIfEmpty(Mono.error(() -> new UsuarioNoEncontradoException("Usuario autenticado no encontrado")));
    }

    @Override
    public Mono<Mantenimiento> buscarPorId(Long id) {
        return mantenimientos.buscarPorId(id)
                .switchIfEmpty(Mono.error(() -> new MantenimientoNoEncontradoException("Mantenimiento no encontrado")));
    }

    @Override
    public Flux<Mantenimiento> listarTodos() {
        return mantenimientos.listarTodos();
    }

    @Override
    public Flux<Mantenimiento> listarPorEmpleado(Long empleadoId) {
        if (empleadoId == null) return Flux.error(new DatoInvalidoException("El id del empleado es obligatorio"));
        return mantenimientos.listarPorEmpleado(empleadoId);
    }
}
