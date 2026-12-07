package org.example.assets.application.services;

import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.application.ports.out.PasswordOut;
import org.example.assets.application.ports.out.EmpleadoOut;
import org.example.assets.application.ports.out.AsignacionRepositoryPort;
import org.example.assets.application.ports.out.MantenimientoRepositoryPort;
import org.example.assets.application.ports.out.UsuarioOut;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Usuario;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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
    public Usuario registrar(Usuario usuario) {
        if (usuario == null) {
            throw new DatoInvalidoException("El usuario no puede ser nulo");
        }
        if (usuario.getUsername() == null || usuario.getUsername().isBlank()) {
            throw new DatoInvalidoException("El username es obligatorio");
        }
        if (usuario.getPassword() == null || usuario.getPassword().isBlank()) {
            throw new DatoInvalidoException("La contrasena es obligatoria");
        }
        validarRolEmpleado(usuario.getRol(), usuario.getEmpleado() != null ? usuario.getEmpleado().getId() : null);

        usuarioOut.buscarPorUsername(usuario.getUsername().trim()).ifPresent(u -> {
            throw new ReglaNegocioException("El nombre de usuario '" + usuario.getUsername() + "' ya se encuentra registrado");
        });
        if (usuario.getEmail() != null && !usuario.getEmail().isBlank()) {
            usuarioOut.buscarPorEmail(usuario.getEmail().trim()).ifPresent(u -> {
                throw new ReglaNegocioException("El email ya esta registrado");
            });
        }
        usuario.setEmail(usuario.getEmail() == null || usuario.getEmail().isBlank()
                ? null : usuario.getEmail().trim());

        if (usuario.getEmpleado() != null && usuario.getEmpleado().getId() != null) {
            long empleadoId = usuario.getEmpleado().getId();
            if (!empleadoOut.existePorId(empleadoId)) {
                throw new RecursoNoEncontradoException("Empleado no encontrado");
            }
            if (usuarioOut.existePorEmpleadoId(empleadoId)) {
                throw new ReglaNegocioException("El empleado ya tiene una cuenta vinculada");
            }
        }
        if (usuario.getPassword() == null || usuario.getPassword().isBlank()) {
            throw new DatoInvalidoException("La contrasena es obligatoria");
        }
        usuario.setPassword(passwordOut.encode(usuario.getPassword()));

        return usuarioOut.guardar(usuario);
    }

    @Override
    public Usuario actualizar(Long id, Usuario cambios) {
        Usuario existente = buscarPorId(id);
        if (cambios == null || cambios.getUsername() == null || cambios.getUsername().isBlank()
                || cambios.getRol() == null) {
            throw new DatoInvalidoException("Username y rol son obligatorios");
        }
        usuarioOut.buscarPorUsername(cambios.getUsername().trim())
                .filter(u -> !u.getId().equals(id))
                .ifPresent(u -> { throw new ReglaNegocioException("El username ya esta registrado"); });
        if (cambios.getEmail() != null && !cambios.getEmail().isBlank()) {
            usuarioOut.buscarPorEmail(cambios.getEmail().trim()).filter(u -> !u.getId().equals(id))
                    .ifPresent(u -> { throw new ReglaNegocioException("El email ya esta registrado"); });
        }

        Long empleadoId = cambios.getEmpleado() != null ? cambios.getEmpleado().getId() : null;
        validarRolEmpleado(cambios.getRol(), empleadoId);
        if (esUltimoAdminActivo(existente)
                && (cambios.getRol() != org.example.assets.domain.models.Rol.ADMIN || !cambios.isActivo())) {
            throw new ReglaNegocioException("No se puede desactivar ni cambiar el rol del ultimo administrador activo");
        }
        if (empleadoId != null) {
            if (!empleadoOut.existePorId(empleadoId)) throw new RecursoNoEncontradoException("Empleado no encontrado");
            if (usuarioOut.existePorEmpleadoIdExcluyendoUsuario(empleadoId, id)) {
                throw new ReglaNegocioException("El empleado ya tiene una cuenta vinculada");
            }
        }
        existente.setUsername(cambios.getUsername().trim());
        if (cambios.getEmail() != null) {
            existente.setEmail(cambios.getEmail().isBlank() ? null : cambios.getEmail().trim());
        }
        existente.setRol(cambios.getRol());
        existente.setActivo(cambios.isActivo());
        existente.setEmpleado(empleadoId == null ? null : empleadoOut.buscarPorId(empleadoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Empleado no encontrado")));
        if (cambios.getPassword() != null && !cambios.getPassword().isBlank()) {
            existente.setPassword(passwordOut.encode(cambios.getPassword()));
        }
        return usuarioOut.guardar(existente);
    }

    @Override
    @Transactional
    public Usuario actualizarPerfil(String usernameActual, String username, String email,
                                    String password, String nombres, String apellidos) {
        Usuario usuario = buscarPorUsername(usernameActual);
        if (username == null || username.isBlank()) throw new DatoInvalidoException("El username es obligatorio");
        usuarioOut.buscarPorUsername(username.trim()).filter(u -> !u.getId().equals(usuario.getId()))
                .ifPresent(u -> { throw new ReglaNegocioException("El username ya esta registrado"); });
        if (email != null && !email.isBlank()) {
            usuarioOut.buscarPorEmail(email.trim()).filter(u -> !u.getId().equals(usuario.getId()))
                    .ifPresent(u -> { throw new ReglaNegocioException("El email ya esta registrado"); });
        }
        usuario.setUsername(username.trim());
        if (email != null) usuario.setEmail(email.isBlank() ? null : email.trim());
        if (password != null && !password.isBlank()) usuario.setPassword(passwordOut.encode(password));
        if (usuario.getEmpleado() != null && (nombres != null || apellidos != null)) {
            if (nombres != null && !nombres.isBlank()) usuario.getEmpleado().setNombres(nombres.trim());
            if (apellidos != null && !apellidos.isBlank()) usuario.getEmpleado().setApellidos(apellidos.trim());
            empleadoOut.guardar(usuario.getEmpleado());
        }
        return usuarioOut.guardar(usuario);
    }

    private void validarRolEmpleado(org.example.assets.domain.models.Rol rol, Long empleadoId) {
        if (rol == null) throw new DatoInvalidoException("El rol es obligatorio");
        if (rol == org.example.assets.domain.models.Rol.EMPLEADO && empleadoId == null) {
            throw new DatoInvalidoException("Las cuentas EMPLEADO deben vincularse con un empleado");
        }
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Usuario existente = buscarPorId(id);
        if (esUltimoAdminActivo(existente)) {
            throw new ReglaNegocioException("No se puede eliminar el ultimo administrador activo");
        }
        if (asignacionOut.existePorGestor(id) || mantenimientoOut.existePorUsuario(id)) {
            throw new ReglaNegocioException("No se puede eliminar un usuario vinculado a historial de asignaciones o mantenimientos");
        }
        usuarioOut.eliminar(id);
    }

    private boolean esUltimoAdminActivo(Usuario usuario) {
        return usuario.getRol() == org.example.assets.domain.models.Rol.ADMIN && usuario.isActivo()
                && usuarioOut.listarTodos().stream()
                .filter(Usuario::isActivo)
                .filter(u -> u.getRol() == org.example.assets.domain.models.Rol.ADMIN)
                .count() <= 1;
    }

    @Override
    public Usuario buscarPorUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new DatoInvalidoException("El username es obligatorio");
        }
        return usuarioOut.buscarPorUsername(username.trim())
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario '" + username + "' no encontrado"));
    }

    @Override
    public Usuario buscarPorId(Long id) {
        if (id == null) {
            throw new DatoInvalidoException("El id del usuario es obligatorio");
        }
        return usuarioOut.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario con id " + id + " no encontrado"));
    }

    @Override
    public List<Usuario> listarTodos() {
        return usuarioOut.listarTodos();
    }
}
