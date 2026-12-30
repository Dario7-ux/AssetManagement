package org.example.assets.application.ports.out;

import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface TipoCambioPort {

    Mono<BigDecimal> convertir(BigDecimal monto, String monedaOrigen, String monedaDestino);
}

