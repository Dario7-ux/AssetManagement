package org.example.assets.infraestructure.securite;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.example.assets.infraestructure.repository.EmpleadoRepository;
import org.example.assets.domain.models.Rol;
import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.example.assets.infraestructure.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.userdetails.ReactiveUserDetailsService;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

@Service
public class UsuarioDetailsService implements ReactiveUserDetailsService {

    private static final Logger log = LoggerFactory.getLogger(UsuarioDetailsService.class);

    private final UsuarioRepository usuarioRepository;

    private final EmpleadoRepository empleadoRepository;

    public UsuarioDetailsService(UsuarioRepository usuarioRepository, EmpleadoRepository empleadoRepository) {
        this.usuarioRepository = usuarioRepository;
        this.empleadoRepository = empleadoRepository;
    }

    /** Termina vacío si el usuario no existe o no tiene un rol válido; el login responde 401. */
    @Override
    public Mono<UserDetails> findByUsername(String username) {
        return usuarioRepository.findByUsername(username)
                .switchIfEmpty(Mono.defer(() -> buscarSinDistinguirMayusculas(username)))
                .switchIfEmpty(Mono.fromRunnable(() ->
                        log.warn("[AUTH] Usuario no encontrado en BD: '{}'", username)))
                .flatMap(this::toUserDetails);
    }

    /** Termina vacío en los mismos casos que {@link #findByUsername}. */
    public Mono<UserDetails> findById(Long id) {
        return usuarioRepository.findById(id).flatMap(this::toUserDetails);
    }

    /** "ANA" entra como "ana". Si hay cuentas antiguas que solo cambian en mayúsculas, exige escribirlo exacto. */
    private Mono<UsuarioEntity> buscarSinDistinguirMayusculas(String username) {
        return usuarioRepository.findByUsernameIgnoreCase(username.trim())
                .collectList()
                .filter(cuentas -> cuentas.size() == 1)
                .map(cuentas -> cuentas.get(0));
    }

    private Mono<UserDetails> toUserDetails(UsuarioEntity usuario) {
        return Mono.justOrEmpty(rolDe(usuario))
                .flatMap(rol -> puedeIngresar(usuario)
                        .map(habilitada -> new CuentaUsuario(usuario.getId(), usuario.getUsername(),
                                usuario.getPassword(), habilitada,
                                List.of(new SimpleGrantedAuthority("ROLE_" + rol.name())))));
    }

    /** Desactivar a un empleado también cierra el acceso de su cuenta. */
    private Mono<Boolean> puedeIngresar(UsuarioEntity usuario) {
        if (!Boolean.TRUE.equals(usuario.getActivo())) return Mono.just(false);
        if (usuario.getEmpleadoId() == null) return Mono.just(true);
        return empleadoRepository.findById(usuario.getEmpleadoId())
                .map(empleado -> Boolean.TRUE.equals(empleado.getActivo()))
                .defaultIfEmpty(true);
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
