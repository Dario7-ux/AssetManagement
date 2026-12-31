package org.example.assets.application.services;

import org.example.assets.application.ports.in.CategoriaUseCase;
import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.application.ports.out.CategoriaRepositoryPort;
import org.example.assets.domain.exception.CategoriaNoEncontradaException;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.DatoDuplicadoException;
import org.example.assets.domain.models.Categoria;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public class CategoriaService implements CategoriaUseCase {
    private final CategoriaRepositoryPort categorias;
    private final ActivoRepositoryPort activos;

    public CategoriaService(CategoriaRepositoryPort categorias, ActivoRepositoryPort activos) {
        this.categorias = categorias;
        this.activos = activos;
    }

    @Override
    public Mono<Categoria> registrar(Categoria categoria) {
        return Mono.defer(() -> {
            validar(categoria);
            return validarUnicos(categoria, null)
                    .then(Mono.defer(() -> categorias.guardar(categoria)));
        });
    }

    @Override
    public Mono<Categoria> actualizar(Long id, Categoria cambios) {
        return buscarPorId(id).flatMap(anterior -> {
            validar(cambios);
            cambios.setId(id);
            cambios.setCreado(anterior.getCreado());
            return validarUnicos(cambios, id)
                    .then(Mono.defer(() -> categorias.guardar(cambios)));
        });
    }

    private void validar(Categoria categoria) {
        if (categoria == null) throw new DatoInvalidoException("La categoría es obligatoria");
        categoria.validar();
        categoria.setCodigo(categoria.getCodigo().trim());
        categoria.setNombre(categoria.getNombre().trim());
    }

    private Mono<Void> validarUnicos(Categoria categoria, Long id) {
        return rechazarSiEsOtra(categorias.buscarPorCodigo(categoria.getCodigo().trim()), id,
                "El código de categoría ya está registrado")
                .then(Mono.defer(() -> rechazarSiEsOtra(categorias.buscarPorNombre(categoria.getNombre().trim()), id,
                        "El nombre de categoría ya está registrado")));
    }

    private Mono<Void> rechazarSiEsOtra(Mono<Categoria> busqueda, Long id, String mensaje) {
        return busqueda.filter(c -> !c.getId().equals(id))
                .flatMap(c -> Mono.error(new DatoDuplicadoException(mensaje)));
    }

    @Override
    @Transactional
    public Mono<Void> eliminar(Long id) {
        return buscarPorId(id)
                .flatMap(categoria -> activos.existePorCategoriaId(id)
                        .doOnNext(categoria::validarEliminacion))
                .then(Mono.defer(() -> categorias.eliminar(id)));
    }

    @Override
    public Mono<Categoria> buscarPorId(Long id) {
        if (id == null) return Mono.error(new DatoInvalidoException("El id de la categoría es obligatorio"));
        return categorias.buscarPorId(id)
                .switchIfEmpty(Mono.error(() ->
                        new CategoriaNoEncontradaException("Categoría con id " + id + " no encontrada")));
    }

    @Override
    public Flux<Categoria> listarTodas() {
        return categorias.listarTodas();
    }
}
