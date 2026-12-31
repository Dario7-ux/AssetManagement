package org.example.assets.domain.models;

import java.nio.charset.StandardCharsets;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.ContrasenaInvalidaException;
import org.example.assets.domain.exception.reglas.CuentaSinEmpleadoException;
import org.example.assets.domain.exception.reglas.UltimoAdministradorException;
import org.example.assets.domain.exception.reglas.UsuarioConHistorialException;

import java.time.LocalDateTime;

public class Usuario {

    private Long id;
    private String username;
    private String email;
    private String password;
    private Rol rol;
    private boolean activo;
    private Empleado empleado;
    private LocalDateTime creado;
    private LocalDateTime modificado;

    public Usuario() {
    }

    public Usuario(Long id, String username, String password, Rol rol, boolean activo, LocalDateTime creado, LocalDateTime modificado) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.rol = rol;
        this.activo = activo;
        this.creado = creado;
        this.modificado = modificado;
    }

    public static Usuario nuevo(String username, String password, Rol rol) {
        LocalDateTime ahora = LocalDateTime.now();
        return new Usuario(null, username, password, rol != null ? rol : Rol.EMPLEADO, true, ahora, ahora);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Empleado getEmpleado() { return empleado; }
    public void setEmpleado(Empleado empleado) { this.empleado = empleado; }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public LocalDateTime getCreado() {
        return creado;
    }

    public void setCreado(LocalDateTime creado) {
        this.creado = creado;
    }

    public LocalDateTime getModificado() {
        return modificado;
    }

    public void setModificado(LocalDateTime modificado) {
        this.modificado = modificado;
    }

    // ===================== Reglas de negocio =====================

    public static final int LONGITUD_MINIMA_CONTRASENA = 6;

    /** BCrypt solo admite contraseñas de hasta 72 bytes. */
    public static final int BYTES_MAXIMOS_CONTRASENA = 72;

    /** Puede entrar al sistema si la cuenta está activa y su empleado, si tiene, también. */
    public boolean puedeIngresar() {
        return activo && (empleado == null || empleado.isActivo());
    }

    /** Regla 1: la contraseña debe tener al menos 6 caracteres y no pasar de 72 bytes. */
    public static void validarContrasena(String contrasenaPlana) {
        if (contrasenaPlana == null || contrasenaPlana.isBlank()) {
            throw new DatoInvalidoException("La contraseña es obligatoria");
        }
        if (contrasenaPlana.length() < LONGITUD_MINIMA_CONTRASENA) {
            throw new ContrasenaInvalidaException("La contraseña debe tener al menos " + LONGITUD_MINIMA_CONTRASENA + " caracteres");
        }
        if (contrasenaPlana.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS_CONTRASENA) {
            throw new ContrasenaInvalidaException("La contraseña es demasiado larga: usa como máximo 72 caracteres");
        }
    }

    /** Regla 2: las cuentas con rol EMPLEADO deben estar vinculadas a un empleado. */
    public static void validarRolEmpleado(Rol rol, Long empleadoId) {
        if (rol == null) throw new DatoInvalidoException("El rol es obligatorio");
        if (rol == Rol.EMPLEADO && empleadoId == null) {
            throw new CuentaSinEmpleadoException("Las cuentas con rol Empleado deben vincularse a un empleado");
        }
    }

    /** Regla 3: el último administrador activo no puede desactivarse ni perder su rol. */
    public void validarCambioDeRolOEstado(boolean esUltimoAdminActivo, Rol nuevoRol, boolean nuevoActivo) {
        if (esUltimoAdminActivo && (nuevoRol != Rol.ADMIN || !nuevoActivo)) {
            throw new UltimoAdministradorException("No se puede desactivar ni cambiar el rol del último administrador activo");
        }
    }

    /** Regla 4: no se elimina el último administrador ni un usuario con historial. */
    public void validarEliminacion(boolean esUltimoAdminActivo, boolean tieneHistorial) {
        if (esUltimoAdminActivo) {
            throw new UltimoAdministradorException("No se puede eliminar el último administrador activo");
        }
        if (tieneHistorial) {
            throw new UsuarioConHistorialException("No se puede eliminar un usuario vinculado a historial de asignaciones o mantenimientos");
        }
    }
}
