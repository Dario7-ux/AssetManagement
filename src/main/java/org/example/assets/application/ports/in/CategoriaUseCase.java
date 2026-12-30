package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Categoria;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface CategoriaUseCase {

    Mono<Categoria> registrar(Categoria categoria);

    Mono<Categoria> actualizar(Long id, Categoria categoria);

    Mono<Void> eliminar(Long id);

    Mono<Categoria> buscarPorId(Long id);

    Flux<Categoria> listarTodas();
}
