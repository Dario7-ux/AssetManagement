package org.example.assets.infraestructure.securite;

import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Rol;
import org.example.assets.domain.models.Usuario;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
public class UsuarioActualService {
    private final UsuarioIn usuarios;
    private final GestionarActivoUseCase activos;

    public UsuarioActualService(UsuarioIn usuarios, GestionarActivoUseCase activos) {
        this.usuarios = usuarios;
        this.activos = activos;
    }

    public Mono<Usuario> obtener() {
        return ReactiveSecurityContextHolder.getContext()
                .mapNotNull(SecurityContext::getAuthentication)
                .filter(Authentication::isAuthenticated)
                .switchIfEmpty(Mono.error(() -> new ReglaNegocioException("No existe un usuario autenticado")))
                .flatMap(authentication -> usuarios.buscarPorUsername(authentication.getName()));
    }

    /** Un EMPLEADO solo accede a los activos que tiene asignados; los demás roles, a todos. */
    public Mono<Void> validarAccesoAlActivo(Long activoId) {
        return obtener()
                .filter(usuario -> usuario.getRol() == Rol.EMPLEADO)
                .flatMap(usuario -> activos.estaAsignadoAEmpleado(activoId, empleadoId(usuario)))
                .filter(asignado -> !asignado)
                .flatMap(ajeno -> Mono.error(new AccessDeniedException(
                        "Solo puede consultar activos asignados actualmente a su empleado")));
    }

    public static Long empleadoId(Usuario usuario) {
        if (usuario.getEmpleado() == null || usuario.getEmpleado().getId() == null) {
            throw new ReglaNegocioException("La cuenta autenticada no está vinculada a un empleado");
        }
        return usuario.getEmpleado().getId();
    }

    public static Long departamentoId(Usuario usuario) {
        if (usuario.getEmpleado() == null || usuario.getEmpleado().getDepartamentoId() == null) {
            throw new ReglaNegocioException("El empleado autenticado no tiene departamento asociado");
        }
        return usuario.getEmpleado().getDepartamentoId();
    }
}
