package org.example.assets.infraestructure.securite;

import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.example.assets.infraestructure.repository.UsuarioJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.example.assets.domain.models.Rol;
import org.springframework.stereotype.Service;

@Service
public class UsuarioDetailsService implements UserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioDetailsService.class);

    private final UsuarioJpaRepository usuarioJpaRepository;

    public UsuarioDetailsService(UsuarioJpaRepository usuarioJpaRepository) {
        this.usuarioJpaRepository = usuarioJpaRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        UsuarioEntity usuario = usuarioJpaRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("[AUTH] Usuario no encontrado en BD: '{}'", username);
                    return new UsernameNotFoundException("Usuario no encontrado con username: " + username);
                });

        String rolAlmacenado = usuario.getRol();
        if (rolAlmacenado == null || rolAlmacenado.isBlank()) {
            throw new UsernameNotFoundException("El usuario no tiene un rol valido");
        }
        String rolLimpio = switch (rolAlmacenado.replaceFirst("^ROLE_", "").toUpperCase()) {
            case "ADMIN" -> Rol.ADMIN.name();
            case "GESTOR", "MANAGER" -> Rol.GESTOR.name();
            case "EMPLEADO", "EMPLOYEE", "USER" -> Rol.EMPLEADO.name();
            default -> throw new UsernameNotFoundException("El usuario tiene un rol desconocido");
        };

        log.info("[AUTH] Usuario cargado de BD: '{}' con rol '{}'", usuario.getUsername(), rolLimpio);

        return User.withUsername(usuario.getUsername())
                .password(usuario.getPassword())
                .roles(rolLimpio)
                .disabled(!Boolean.TRUE.equals(usuario.getActivo()))
                .build();
    }
}
