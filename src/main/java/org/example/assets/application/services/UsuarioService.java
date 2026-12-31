package org.example.assets.application.services;

import java.util.Objects;
import org.example.assets.domain.exception.EmpleadoNoEncontradoException;
import org.example.assets.domain.exception.UsuarioNoEncontradoException;
import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.application.ports.out.AsignacionRepositoryPort;
import org.example.assets.application.ports.out.EmpleadoOut;
import org.example.assets.application.ports.out.MantenimientoRepositoryPort;
import org.example.assets.application.ports.out.PasswordOut;
import org.example.assets.application.ports.out.UsuarioOut;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.DatoDuplicadoException;
import org.example.assets.domain.exception.reglas.EmpleadoYaTieneCuentaException;
import org.example.assets.domain.exception.reglas.VinculoConEmpleadoInactivoException;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.Rol;
import org.example.assets.domain.models.Usuario;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class UsuarioService implements UsuarioIn {

    private final UsuarioOut usuarioOut;
    private final PasswordOut passwordOut;
    private final EmpleadoOut empleadoOut;
    private final AsignacionRepositoryPort asignacionOut;
    private final MantenimientoRepositoryPort mantenimientoOut;

    public UsuarioService(UsuarioOut usuarioOut, PasswordOut passwordOut, EmpleadoOut empleadoOut,
                          AsignacionRepositoryPort asignacionOut, MantenimientoRepositoryPort mantenimientoOut) {
        this.usuarioOut = usuarioOut;
        this.passwordOut = passwordOut;
        this.empleadoOut = empleadoOut;
        this.asignacionOut = asignacionOut;
        this.mantenimientoOut = mantenimientoOut;
    }

    @Override
    public Mono<Usuario> registrar(Usuario usuario) {
        return Mono.defer(() -> {
            if (usuario == null) {
                throw new DatoInvalidoException("El usuario no puede ser nulo");
            }
            if (esVacio(usuario.getUsername())) {
                throw new DatoInvalidoException("El username es obligatorio");
            }
            Usuario.validarContrasena(usuario.getPassword());
            Long empleadoId = empleadoIdDe(usuario);
            Usuario.validarRolEmpleado(usuario.getRol(), empleadoId);

            return validarUsernameUnico(usuario.getUsername(), null,
                    "El nombre de usuario '" + usuario.getUsername() + "' ya se encuentra registrado")
                    .then(Mono.defer(() -> validarEmailUnico(usuario.getEmail(), null, "El email ya está registrado")))
                    .then(Mono.defer(() -> validarEmpleadoDisponible(empleadoId, null, true)))
                    .then(Mono.defer(() -> passwordOut.encode(usuario.getPassword())))
                    .flatMap(hash -> {
                        usuario.setUsername(usuario.getUsername().trim());
                        usuario.setEmail(normalizarEmail(usuario.getEmail()));
                        usuario.setPassword(hash);
                        return usuarioOut.guardar(usuario);
                    });
        });
    }

    @Override
    public Mono<Usuario> actualizar(Long id, Usuario cambios) {
        return buscarPorId(id).flatMap(existente -> {
            if (cambios == null || esVacio(cambios.getUsername()) || cambios.getRol() == null) {
                throw new DatoInvalidoException("Username y rol son obligatorios");
            }
            Long empleadoId = empleadoIdDe(cambios);
            return validarUsernameUnico(cambios.getUsername(), id, "El username ya esta registrado")
                    .then(Mono.defer(() -> validarEmailUnico(cambios.getEmail(), id, "El email ya esta registrado")))
                    .then(Mono.defer(() -> validarRol(existente, cambios, empleadoId)))
                    .then(Mono.defer(() -> validarEmpleadoDisponible(empleadoId, id,
                            !Objects.equals(empleadoId, empleadoIdDe(existente)))))
                    .then(Mono.defer(() -> aplicarCambios(existente, cambios, empleadoId)))
                    .then(Mono.defer(() -> usuarioOut.guardar(existente)));
        });
    }

    private Mono<Void> validarRol(Usuario existente, Usuario cambios, Long empleadoId) {
        Usuario.validarRolEmpleado(cambios.getRol(), empleadoId);
        return esUltimoAdminActivo(existente)
                .doOnNext(ultimoAdmin ->
                        existente.validarCambioDeRolOEstado(ultimoAdmin, cambios.getRol(), cambios.isActivo()))
                .then();
    }

    private Mono<Void> aplicarCambios(Usuario existente, Usuario cambios, Long empleadoId) {
        existente.setUsername(cambios.getUsername().trim());
        if (cambios.getEmail() != null) existente.setEmail(normalizarEmail(cambios.getEmail()));
        existente.setRol(cambios.getRol());
        existente.setActivo(cambios.isActivo());
        existente.setEmpleado(null);
        return Mono.justOrEmpty(empleadoId)
                .flatMap(this::buscarEmpleado)
                .doOnNext(existente::setEmpleado)
                .then(Mono.defer(() -> cambiarContrasena(existente, cambios.getPassword())));
    }

    @Override
    @Transactional
    public Mono<Usuario> actualizarPerfil(String usernameActual, String username, String email,
                                          String password, String nombres, String apellidos) {
        return buscarPorUsername(usernameActual).flatMap(usuario -> {
            if (esVacio(username)) throw new DatoInvalidoException("El username es obligatorio");
            return validarUsernameUnico(username, usuario.getId(), "El username ya esta registrado")
                    .then(Mono.defer(() -> validarEmailUnico(email, usuario.getId(), "El email ya esta registrado")))
                    .then(Mono.defer(() -> {
                        usuario.setUsername(username.trim());
                        if (email != null) usuario.setEmail(normalizarEmail(email));
                        return cambiarContrasena(usuario, password);
                    }))
                    .then(Mono.defer(() -> actualizarNombres(usuario.getEmpleado(), nombres, apellidos)))
                    .then(Mono.defer(() -> usuarioOut.guardar(usuario)));
        });
    }

    private Mono<Void> actualizarNombres(Empleado empleado, String nombres, String apellidos) {
        if (empleado == null || (nombres == null && apellidos == null)) return Mono.empty();
        if (!esVacio(nombres)) empleado.setNombres(nombres.trim());
        if (!esVacio(apellidos)) empleado.setApellidos(apellidos.trim());
        return empleadoOut.guardar(empleado).then();
    }

    /** Cambia la contraseña solo si se envió una nueva. */
    private Mono<Void> cambiarContrasena(Usuario usuario, String nueva) {
        if (esVacio(nueva)) return Mono.empty();
        Usuario.validarContrasena(nueva);
        return passwordOut.encode(nueva).doOnNext(usuario::setPassword).then();
    }

    @Override
    @Transactional
    public Mono<Void> eliminar(Long id) {
        return buscarPorId(id)
                .flatMap(existente -> esUltimoAdminActivo(existente)
                        .flatMap(ultimoAdmin -> tieneHistorial(id)
                                .doOnNext(tieneHistorial ->
                                        existente.validarEliminacion(ultimoAdmin, tieneHistorial))))
                .then(Mono.defer(() -> usuarioOut.eliminar(id)));
    }

    private Mono<Boolean> tieneHistorial(Long id) {
        return asignacionOut.existePorGestor(id)
                .flatMap(gestiona -> gestiona ? Mono.just(true) : mantenimientoOut.existePorUsuario(id));
    }

    private Mono<Boolean> esUltimoAdminActivo(Usuario usuario) {
        if (usuario.getRol() != Rol.ADMIN || !usuario.puedeIngresar()) return Mono.just(false);
        return usuarioOut.listarTodos()
                .filter(u -> u.puedeIngresar() && u.getRol() == Rol.ADMIN)
                .count()
                .map(administradores -> administradores <= 1);
    }

    private Mono<Void> validarUsernameUnico(String username, Long id, String mensaje) {
        return rechazarSiExiste(usuarioOut.existeOtroConUsername(username.trim(), id), mensaje);
    }

    private Mono<Void> validarEmailUnico(String email, Long id, String mensaje) {
        return esVacio(email) ? Mono.empty()
                : rechazarSiExiste(usuarioOut.existeOtroConEmail(email.trim(), id), mensaje);
    }

    private Mono<Void> rechazarSiExiste(Mono<Boolean> busqueda, String mensaje) {
        return busqueda.filter(Boolean::booleanValue)
                .flatMap(existe -> Mono.error(new DatoDuplicadoException(mensaje)));
    }

    /**
     * El empleado debe existir y no tener otra cuenta. {@code usuarioId} es nulo al registrar.
     * Un vínculo nuevo exige que el empleado esté activo; uno que ya existía se conserva.
     */
    private Mono<Void> validarEmpleadoDisponible(Long empleadoId, Long usuarioId, boolean vinculoNuevo) {
        if (empleadoId == null) return Mono.empty();
        return buscarEmpleado(empleadoId)
                .doOnNext(empleado -> {
                    if (vinculoNuevo && !empleado.isActivo()) {
                        throw new VinculoConEmpleadoInactivoException("No se puede vincular la cuenta a un empleado desactivado");
                    }
                })
                .flatMap(empleado -> usuarioId == null
                        ? usuarioOut.existePorEmpleadoId(empleadoId)
                        : usuarioOut.existePorEmpleadoIdExcluyendoUsuario(empleadoId, usuarioId))
                .filter(Boolean::booleanValue)
                .flatMap(vinculado -> Mono.error(
                        new EmpleadoYaTieneCuentaException("El empleado ya tiene una cuenta vinculada")));
    }

    private Mono<Empleado> buscarEmpleado(Long empleadoId) {
        return empleadoOut.buscarPorId(empleadoId).switchIfEmpty(empleadoNoEncontrado());
    }

    private static <T> Mono<T> empleadoNoEncontrado() {
        return Mono.error(() -> new EmpleadoNoEncontradoException("Empleado no encontrado"));
    }

    private static Long empleadoIdDe(Usuario usuario) {
        return usuario.getEmpleado() != null ? usuario.getEmpleado().getId() : null;
    }

    private static String normalizarEmail(String email) {
        return esVacio(email) ? null : email.trim();
    }

    private static boolean esVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    @Override
    public Mono<Usuario> buscarPorUsername(String username) {
        if (esVacio(username)) {
            return Mono.error(new DatoInvalidoException("El username es obligatorio"));
        }
        return usuarioOut.buscarPorUsername(username.trim())
                .switchIfEmpty(Mono.error(() ->
                        new UsuarioNoEncontradoException("Usuario '" + username + "' no encontrado")));
    }

    @Override
    public Mono<Usuario> buscarPorId(Long id) {
        if (id == null) {
            return Mono.error(new DatoInvalidoException("El id del usuario es obligatorio"));
        }
        return usuarioOut.buscarPorId(id)
                .switchIfEmpty(Mono.error(() ->
                        new UsuarioNoEncontradoException("Usuario con id " + id + " no encontrado")));
    }

    @Override
    public Flux<Usuario> listarTodos() {
        return usuarioOut.listarTodos();
    }
}
