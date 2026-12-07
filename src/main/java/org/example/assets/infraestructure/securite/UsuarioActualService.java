package org.example.assets.infraestructure.securite;

import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Usuario;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class UsuarioActualService {
    private final UsuarioIn usuarios;

    public UsuarioActualService(UsuarioIn usuarios) {
        this.usuarios = usuarios;
    }

    public Usuario obtener() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || authentication.getName() == null || "anonymousUser".equals(authentication.getName())) {
            throw new ReglaNegocioException("No existe un usuario autenticado");
        }
        return usuarios.buscarPorUsername(authentication.getName());
    }

    public Long empleadoId() {
        Usuario usuario = obtener();
        if (usuario.getEmpleado() == null || usuario.getEmpleado().getId() == null) {
            throw new ReglaNegocioException("La cuenta autenticada no está vinculada a un empleado");
        }
        return usuario.getEmpleado().getId();
    }

    public Long departamentoId() {
        Usuario usuario = obtener();
        if (usuario.getEmpleado() == null || usuario.getEmpleado().getDepartamentoId() == null) {
            throw new ReglaNegocioException("El empleado autenticado no tiene departamento asociado");
        }
        return usuario.getEmpleado().getDepartamentoId();
    }
}
