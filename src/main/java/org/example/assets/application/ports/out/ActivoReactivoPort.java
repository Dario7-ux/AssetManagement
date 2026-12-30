package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Activo;
import reactor.core.publisher.Mono;

public interface ActivoReactivoPort {

    /** Emite el activo, o termina vacío si no existe. */
    Mono<Activo> buscarPorId(Long id);
}
