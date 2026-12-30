package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Categoria;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface CategoriaRepositoryPort {

    Mono<Categoria> guardar(Categoria categoria);

    Mono<Categoria> buscarPorId(Long id);

    Mono<Categoria> buscarPorCodigo(String codigo);

    Mono<Categoria> buscarPorNombre(String nombre);

    Flux<Categoria> listarTodas();

    Mono<Void> eliminar(Long id);
}
