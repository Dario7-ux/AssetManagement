package org.example.assets.infraestructure.securite;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.authentication.UserDetailsRepositoryReactiveAuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http, JWTService jwtService,
                                                         UsuarioDetailsService usuarioDetailsService) {
        return http
                .cors(Customizer.withDefaults())
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                // Sin sesión: cada petición se autentica con su token.
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(auth -> auth
                        .pathMatchers("/api/v1/auth/**").permitAll()
                        .pathMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html", "/webjars/**").permitAll()
                        .pathMatchers("/api/v1/perfil/**").authenticated()
                        .pathMatchers(HttpMethod.GET, "/api/v1/usuarios/**").hasRole("ADMIN")
                        .pathMatchers("/api/v1/usuarios/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/empleados/directorio").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/empleados/{id}").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/empleados/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.POST, "/api/v1/empleados/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/empleados/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/v1/empleados/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/departamentos/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/departamentos/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/departamentos/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/v1/departamentos/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/categorias/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/categorias/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/categorias/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/api/v1/categorias/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.GET, "/api/v1/activos").hasAnyRole("ADMIN", "GESTOR")
                        // El empleado solo consulta el detalle de los activos que tiene asignados.
                        .pathMatchers(HttpMethod.GET, "/api/v1/activos/**").hasAnyRole("ADMIN", "GESTOR", "EMPLEADO")
                        .pathMatchers(HttpMethod.POST, "/api/v1/activos/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/activos/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.DELETE, "/api/v1/activos/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers("/api/v1/depreciaciones/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/mis").hasRole("EMPLEADO")
                        .pathMatchers(HttpMethod.GET, "/api/v1/asignaciones/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.POST, "/api/v1/asignaciones/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/asignaciones/**").hasAnyRole("ADMIN", "GESTOR")
                        .pathMatchers(HttpMethod.GET, "/api/v1/mantenimientos/**").hasAnyRole("ADMIN", "GESTOR", "EMPLEADO")
                        .pathMatchers(HttpMethod.POST, "/api/v1/mantenimientos/**").hasRole("EMPLEADO")
                        .pathMatchers(HttpMethod.PUT, "/api/v1/mantenimientos/**").hasAnyRole("ADMIN", "GESTOR")
                        .anyExchange().authenticated()
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((exchange, authEx) ->
                                escribirError(exchange, HttpStatus.UNAUTHORIZED, "No autorizado"))
                        .accessDeniedHandler((exchange, accessEx) ->
                                escribirError(exchange, HttpStatus.FORBIDDEN, "Acceso denegado"))
                )
                .addFilterAt(new JWTFilter(jwtService, usuarioDetailsService), SecurityWebFiltersOrder.AUTHENTICATION)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration corsConfig = new CorsConfiguration();
        corsConfig.setAllowedOrigins(List.of("http://localhost:4200"));
        corsConfig.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        corsConfig.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/api/v1/**", corsConfig);
        return source;
    }

    @Bean
    public ReactiveAuthenticationManager authenticationManager(
            UsuarioDetailsService usuarioDetailsService,
            PasswordEncoder passwordEncoder) {
        var manager = new UserDetailsRepositoryReactiveAuthenticationManager(usuarioDetailsService);
        manager.setPasswordEncoder(passwordEncoder);
        return manager;
    }

    private Mono<Void> escribirError(ServerWebExchange exchange, HttpStatus status, String mensaje) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"success\":false,\"message\":\"" + mensaje + "\",\"results\":null}";
        return response.writeWith(Mono.fromSupplier(() ->
                response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8))));
    }
}
