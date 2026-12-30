package org.example.assets.infraestructure.adapters;

import reactor.core.publisher.Flux;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * R2DBC no carga relaciones como JPA. Cada adapter busca en una sola consulta (WHERE id IN ...)
 * los registros relacionados de toda la lista, en lugar de una consulta por fila.
 */
final class Relaciones {

    private Relaciones() {
    }

    static <T> Set<Long> ids(Collection<T> filas, Function<T, Long> campo) {
        return filas.stream().map(campo).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    /** Junta las filas en una lista y las completa conservando el orden de la consulta. */
    static <E, D> Flux<D> completar(Flux<E> filas, Function<List<E>, Flux<D>> completarLista) {
        return filas.collectList()
                .filter(lista -> !lista.isEmpty())
                .flatMapMany(completarLista);
    }
}
