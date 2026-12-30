package org.example.assets.infraestructure.securite;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

/** Registra método, ruta, usuario y duración. Se ejecuta después de la cadena de seguridad. */
@Component
public class LogInFilter implements WebFilter {

    private static final Logger log = LoggerFactory.getLogger(LogInFilter.class);

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        if (!request.getPath().value().startsWith("/api/")) {
            return chain.filter(exchange);
        }
        long inicio = System.currentTimeMillis();
        return ReactiveSecurityContextHolder.getContext()
                .mapNotNull(contexto -> contexto.getAuthentication().getName())
                .defaultIfEmpty("Anonimo")
                .flatMap(usuario -> chain.filter(exchange)
                        .doFinally(fin -> log.info("-- {} {} - {} - {} ms", request.getMethod(),
                                request.getPath().value(), usuario, System.currentTimeMillis() - inicio)));
    }
}
