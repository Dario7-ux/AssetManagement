package org.example.assets.infraestructure.securite;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.Optional;

/** No es @Component: WebFlux lo ejecutaría también fuera de la cadena de seguridad (ver SecurityConfig). */
public class JWTFilter implements WebFilter {

    private static final String PREFIJO = "Bearer ";

    private final JWTService jwtService;
    private final UsuarioDetailsService usuarioDetailsService;

    public JWTFilter(JWTService jwtService, UsuarioDetailsService usuarioDetailsService) {
        this.jwtService = jwtService;
        this.usuarioDetailsService = usuarioDetailsService;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        // Optional evita usar switchIfEmpty con la cadena, que siempre termina vacía y se ejecutaría dos veces.
        return autenticar(exchange)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(auth -> auth
                        .map(a -> chain.filter(exchange)
                                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(a)))
                        .orElseGet(() -> chain.filter(exchange)));
    }

    /** Termina vacío si no hay token, si no es válido o si el usuario no existe o está inactivo. */
    private Mono<Authentication> autenticar(ServerWebExchange exchange) {
        return Mono.justOrEmpty(exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION))
                .filter(header -> header.startsWith(PREFIJO))
                .mapNotNull(header -> jwtService.leer(header.substring(PREFIJO.length())))
                .onErrorResume(ex -> ex instanceof JwtException || ex instanceof IllegalArgumentException,
                        ex -> Mono.empty())
                .flatMap(this::buscarCuenta)
                .filter(UserDetails::isEnabled)
                .map(usuario -> new UsernamePasswordAuthenticationToken(
                        usuario.getUsername(), null, usuario.getAuthorities()));
    }

    /** Busca por id, que no cambia al editar el username. Los tokens anteriores solo traen el username. */
    private Mono<UserDetails> buscarCuenta(Claims datos) {
        if (datos.get(JWTService.CLAIM_USUARIO_ID) instanceof Number id) {
            return usuarioDetailsService.findById(id.longValue());
        }
        return Mono.justOrEmpty(datos.getSubject()).flatMap(usuarioDetailsService::findByUsername);
    }
}
