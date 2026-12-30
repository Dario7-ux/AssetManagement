package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.EstadoActivo;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface ActivoRepositoryPort {

    Mono<Activo> guardar(Activo activo);

    Mono<Activo> buscarPorId(Long id);

    Mono<Activo> buscarPorCodigoInventario(String codigoInventario);

    Mono<Activo> buscarPorNumeroSerie(String numeroSerie);

    Flux<Activo> listarTodos();

    Flux<Activo> listarPorEstado(EstadoActivo estado);

    Mono<Boolean> existePorCategoriaId(Long categoriaId);

    Mono<Activo> buscarPorIdConBloqueo(Long id);

    Mono<Void> eliminar(Long id);
}
