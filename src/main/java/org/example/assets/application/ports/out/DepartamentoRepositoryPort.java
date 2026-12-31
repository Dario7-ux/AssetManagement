package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Departamento;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface DepartamentoRepositoryPort {

    Mono<Departamento> guardar(Departamento departamento);

    Mono<Departamento> buscarPorId(Long id);
    /** Bloquea el departamento hasta el fin de la transacción para revisar su presupuesto sin cruces. */
    Mono<Departamento> buscarPorIdConBloqueo(Long id);

    Mono<Departamento> buscarPorCodigo(String codigo);

    Flux<Departamento> listarTodos();

    Mono<Departamento> buscarPorNombre(String nombre);

    Mono<Void> eliminar(Long id);
}
