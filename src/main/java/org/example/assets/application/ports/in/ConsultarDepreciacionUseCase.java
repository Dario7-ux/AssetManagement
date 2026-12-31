package org.example.assets.application.ports.in;

import org.example.assets.domain.models.DepreciacionActivo;
import org.example.assets.domain.models.Depreciacion;
import org.example.assets.domain.models.PeriodoDepreciacion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ConsultarDepreciacionUseCase {

    /** Resumen de la depreciación del activo hasta hoy. */
    Mono<Depreciacion> consultar(Long activoId);

    /** Un elemento por cada año, desde la adquisición hasta hoy. */
    Flux<PeriodoDepreciacion> historialAnual(Long activoId);

    /** Todos los activos que no están de baja, con su depreciación. */
    Flux<DepreciacionActivo> listar();
}
