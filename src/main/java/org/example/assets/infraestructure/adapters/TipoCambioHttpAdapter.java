package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.TipoCambioPort;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Map;

@Component
public class TipoCambioHttpAdapter implements TipoCambioPort {

    private static final Logger log = LoggerFactory.getLogger(TipoCambioHttpAdapter.class);
    private static final Duration TIEMPO_MAXIMO = Duration.ofSeconds(10);

    private final WebClient webClient;
    private final String apiUrl;

    public TipoCambioHttpAdapter(@Value("${assetmanagement.tipo-cambio.api-url:https://open.er-api.com/v6/latest}") String apiUrl) {
        this.apiUrl = apiUrl;
        this.webClient = WebClient.create();
    }

    @Override
    public Mono<BigDecimal> convertir(BigDecimal monto, String monedaOrigen, String monedaDestino) {
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            return Mono.just(BigDecimal.ZERO);
        }
        return obtenerTasaDeCambio(monedaOrigen, monedaDestino)
                .map(tasa -> monto.multiply(tasa).setScale(2, RoundingMode.HALF_UP));
    }

    private Mono<BigDecimal> obtenerTasaDeCambio(String monedaOrigen, String monedaDestino) {
        if (monedaOrigen == null || monedaDestino == null) {
            return Mono.just(BigDecimal.ONE);
        }
        String origen = monedaOrigen.trim().toUpperCase();
        String destino = monedaDestino.trim().toUpperCase();
        if (origen.equals(destino)) {
            return Mono.just(BigDecimal.ONE);
        }

        return webClient.get()
                .uri(apiUrl + "/{origen}", origen)
                .retrieve()
                .bodyToMono(RespuestaTasas.class)
                .timeout(TIEMPO_MAXIMO)
                .filter(respuesta -> respuesta.rates() != null && respuesta.rates().get(destino) != null)
                .map(respuesta -> respuesta.rates().get(destino).setScale(6, RoundingMode.HALF_UP))
                .switchIfEmpty(Mono.error(() ->
                        new DatoInvalidoException("La API externa no retorno tasa de cambio para " + destino)))
                .doOnNext(tasa -> log.info("[HTTP API EXTERNA] Tasa obtenida en vivo de {} a {}: {}", origen, destino, tasa))
                .onErrorMap(ex -> {
                    log.warn("[HTTP ADAPTER] Error consultando API externa de tipo de cambio ({}): {}", apiUrl, ex.getMessage());
                    return new DatoInvalidoException("No fue posible consultar la tasa de cambio externa para "
                            + origen + " -> " + destino + ": " + ex.getMessage());
                });
    }

    private record RespuestaTasas(Map<String, BigDecimal> rates) {
    }
}
