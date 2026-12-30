package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Departamento;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DepartamentoUseCase {

    Mono<Departamento> registrar(Departamento departamento);

    Mono<Departamento> actualizar(Long id, Departamento departamento);

    Mono<Void> eliminar(Long id);

    Mono<Departamento> buscarPorId(Long id);

    Flux<Departamento> listarTodos();
}
