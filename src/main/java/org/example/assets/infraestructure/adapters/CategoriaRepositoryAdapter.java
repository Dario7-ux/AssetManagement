package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.CategoriaRepositoryPort;
import org.example.assets.domain.models.Categoria;
import org.example.assets.infraestructure.mappers.CategoriaMapper;
import org.example.assets.infraestructure.repository.CategoriaRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class CategoriaRepositoryAdapter implements CategoriaRepositoryPort {

    private final CategoriaRepository categoriaRepository;

    public CategoriaRepositoryAdapter(CategoriaRepository categoriaRepository) {
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    public Mono<Categoria> guardar(Categoria categoria) {
        return categoriaRepository.save(CategoriaMapper.toEntity(categoria))
                .map(CategoriaMapper::toDomain);
    }

    @Override
    public Mono<Categoria> buscarPorId(Long id) {
        return categoriaRepository.findById(id)
                .map(CategoriaMapper::toDomain);
    }

    @Override
    public Mono<Categoria> buscarPorCodigo(String codigo) {
        return categoriaRepository.findByCodigo(codigo)
                .map(CategoriaMapper::toDomain);
    }

    @Override
    public Mono<Categoria> buscarPorNombre(String nombre) {
        return categoriaRepository.findByNombre(nombre)
                .map(CategoriaMapper::toDomain);
    }

    @Override
    public Flux<Categoria> listarTodas() {
        return categoriaRepository.findAllByOrderByIdDesc()
                .map(CategoriaMapper::toDomain);
    }

    @Override
    public Mono<Void> eliminar(Long id) {
        return categoriaRepository.deleteById(id);
    }
}
