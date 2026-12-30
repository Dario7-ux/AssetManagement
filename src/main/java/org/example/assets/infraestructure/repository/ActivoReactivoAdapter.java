package org.example.assets.infraestructure.repository;

import org.example.assets.application.ports.out.ActivoReactivoPort;
import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.domain.models.Activo;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

/** JPA es bloqueante: la consulta se ejecuta en el scheduler para hilos bloqueantes. */
@Component
public class ActivoReactivoAdapter implements ActivoReactivoPort {

    private final ActivoRepositoryPort activos;
    private final Scheduler hilosBloqueantes;

    public ActivoReactivoAdapter(ActivoRepositoryPort activos, Scheduler hilosBloqueantes) {
        this.activos = activos;
        this.hilosBloqueantes = hilosBloqueantes;
    }

    @Override
    public Mono<Activo> buscarPorId(Long id) {
        return Mono.fromCallable(() -> activos.buscarPorId(id))
                .subscribeOn(hilosBloqueantes)
                .flatMap(Mono::justOrEmpty);
    }
}
