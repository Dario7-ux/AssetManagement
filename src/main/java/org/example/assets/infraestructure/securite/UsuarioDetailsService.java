package org.example.assets.infraestructure.securite;

import org.example.assets.domain.models.Rol;
import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.example.assets.infraestructure.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.ReactiveUserDetailsService;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class UsuarioDetailsService implements ReactiveUserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioDetailsService.class);

    private final UsuarioRepository usuarioRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    /** Termina vacío si el usuario no existe o no tiene un rol válido; el login responde 401. */
    @Override
    public Mono<UserDetails> findByUsername(String username) {
        return usuarioRepository.findByUsername(username)
                .switchIfEmpty(Mono.fromRunnable(() ->
                        log.warn("[AUTH] Usuario no encontrado en BD: '{}'", username)))
                .flatMap(usuario -> Mono.justOrEmpty(rolDe(usuario))
                        .map(rol -> toUserDetails(usuario, rol)));
    }

    private UserDetails toUserDetails(UsuarioEntity usuario, Rol rol) {
        log.info("[AUTH] Usuario cargado de BD: '{}' con rol '{}'", usuario.getUsername(), rol);
        return User.withUsername(usuario.getUsername())
                .password(usuario.getPassword())
                .roles(rol.name())
                .disabled(!Boolean.TRUE.equals(usuario.getActivo()))
                .build();
    }

    private Rol rolDe(UsuarioEntity usuario) {
        String almacenado = usuario.getRol() == null ? "" : usuario.getRol();
        return switch (almacenado.replaceFirst("^ROLE_", "").toUpperCase()) {
            case "ADMIN" -> Rol.ADMIN;
            case "GESTOR", "MANAGER" -> Rol.GESTOR;
            case "EMPLEADO", "EMPLOYEE", "USER" -> Rol.EMPLEADO;
            default -> {
                log.warn("[AUTH] El usuario '{}' no tiene un rol valido", usuario.getUsername());
                yield null;
            }
        };
    }
}
