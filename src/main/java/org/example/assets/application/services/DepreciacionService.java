package org.example.assets.application.services;

import org.example.assets.domain.models.EstadoActivo;
import org.example.assets.domain.models.DepreciacionActivo;
import org.example.assets.domain.exception.ActivoNoEncontradoException;
import org.example.assets.application.ports.in.ConsultarDepreciacionUseCase;
import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.models.Depreciacion;
import org.example.assets.domain.models.PeriodoDepreciacion;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.LocalDate;

public class DepreciacionService implements ConsultarDepreciacionUseCase {

    private final ActivoRepositoryPort activos;
    private final Clock reloj;

    public DepreciacionService(ActivoRepositoryPort activos, Clock reloj) {
        this.activos = activos;
        this.reloj = reloj;
    }

    @Override
    public Mono<Depreciacion> consultar(Long activoId) {
        return calcular(activoId);
    }

    @Override
    public Flux<PeriodoDepreciacion> historialAnual(Long activoId) {
        return calcular(activoId).flatMapIterable(Depreciacion::periodos);
    }

    @Override
    public Flux<DepreciacionActivo> listar() {
        return activos.listarTodos()
                .filter(activo -> activo.getEstado() != EstadoActivo.DE_BAJA)
                .map(activo -> new DepreciacionActivo(activo, Depreciacion.calcular(activo, LocalDate.now(reloj))));
    }

    private Mono<Depreciacion> calcular(Long activoId) {
        if (activoId == null) {
            return Mono.error(new DatoInvalidoException("El id del activo es obligatorio"));
        }
        return activos.buscarPorId(activoId)
                .switchIfEmpty(Mono.error(() ->
                        new ActivoNoEncontradoException("Activo con id " + activoId + " no encontrado")))
                .map(activo -> Depreciacion.calcular(activo, LocalDate.now(reloj)));
    }
}
