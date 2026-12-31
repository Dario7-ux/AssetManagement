package org.example.assets.application.services;

import org.example.assets.domain.models.Rol;
import org.example.assets.domain.exception.DepartamentoNoEncontradoException;
import org.example.assets.domain.exception.EmpleadoNoEncontradoException;
import org.example.assets.application.ports.in.EmpleadoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.DatoDuplicadoException;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.EstadoAsignacion;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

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
    public Mono<Empleado> registrar(Empleado empleado) {
        return Mono.defer(() -> {
            validar(empleado);
            return validarCedulaUnica(empleado, null)
                    .then(Mono.defer(() -> guardarConDepartamento(empleado)));
        });
    }

    @Override
    public Mono<Empleado> actualizar(Long id, Empleado empleado) {
        return buscarPorId(id).flatMap(anterior -> {
            validar(empleado);
            return validarCedulaUnica(empleado, id)
                    .then(Mono.defer(() -> tieneActivosAsignados(id)))
                    .doOnNext(tieneActivos -> anterior.validarCambios(empleado, tieneActivos))
                    .then(Mono.defer(() -> esUltimoAdministrador(id)))
                    .doOnNext(ultimoAdmin -> anterior.validarDesactivacion(empleado, ultimoAdmin))
                    .flatMap(ultimoAdmin -> {
                        empleado.setId(id);
                        return guardarConDepartamento(empleado);
                    });
        });
    }

    private Mono<Boolean> esUltimoAdministrador(Long empleadoId) {
        return usuarioOut.listarTodos()
                .filter(usuario -> usuario.getRol() == Rol.ADMIN && usuario.puedeIngresar())
                .collectList()
                .map(administradores -> administradores.size() == 1
                        && administradores.get(0).getEmpleado() != null
                        && empleadoId.equals(administradores.get(0).getEmpleado().getId()));
    }

    private void validar(Empleado empleado) {
        if (empleado == null) throw new DatoInvalidoException("El empleado es obligatorio");
        empleado.validar();
    }

    private Mono<Void> validarCedulaUnica(Empleado empleado, Long id) {
        return empleadoOut.buscarPorCedula(empleado.getCedula().trim())
                .filter(e -> !e.getId().equals(id))
                .flatMap(e -> Mono.error(new DatoDuplicadoException("La cédula ya está registrada")));
    }

    private Mono<Empleado> guardarConDepartamento(Empleado empleado) {
        return departamentoOut.buscarPorId(empleado.getDepartamentoId())
                .switchIfEmpty(Mono.error(() -> new DepartamentoNoEncontradoException("Departamento no encontrado")))
                .flatMap(departamento -> {
                    empleado.setDepartamento(departamento);
                    empleado.setCedula(empleado.getCedula().trim());
                    return empleadoOut.guardar(empleado);
                });
    }

    private Mono<Boolean> tieneActivosAsignados(Long empleadoId) {
        return asignacionOut.listarPorEmpleadoId(empleadoId)
                .any(a -> a.getEstadoAsignacion() == EstadoAsignacion.ACTIVA);
    }

    @Override
    public Mono<Empleado> buscarPorId(Long id) {
        if (id == null) return Mono.error(new DatoInvalidoException("El id del empleado es obligatorio"));
        return empleadoOut.buscarPorId(id)
                .switchIfEmpty(Mono.error(() -> new EmpleadoNoEncontradoException("Empleado no encontrado")));
    }

    @Override
    public Flux<Empleado> listarActivos() {
        return empleadoOut.listarActivos();
    }

    @Override
    public Flux<Empleado> listarTodos() {
        return empleadoOut.listarTodos();
    }

    @Override
    @Transactional
    public Mono<Void> eliminar(Long id) {
        return buscarPorId(id)
                .flatMap(empleado -> usuarioOut.existePorEmpleadoId(id)
                        .flatMap(tieneCuenta -> tieneHistorial(id)
                                .doOnNext(tieneHistorial ->
                                        empleado.validarEliminacion(tieneCuenta, tieneHistorial))))
                .then(Mono.defer(() -> empleadoOut.eliminar(id)));
    }

    private Mono<Boolean> tieneHistorial(Long id) {
        return asignacionOut.listarPorEmpleadoId(id).hasElements()
                .flatMap(tieneAsignaciones -> tieneAsignaciones
                        ? Mono.just(true)
                        : mantenimientoOut.existePorEmpleado(id));
    }
}
