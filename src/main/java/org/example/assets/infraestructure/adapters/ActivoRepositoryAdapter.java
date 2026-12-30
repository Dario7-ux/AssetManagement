package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.EstadoActivo;
import org.example.assets.infraestructure.entities.ActivoEntity;
import org.example.assets.infraestructure.entities.CategoriaEntity;
import org.example.assets.infraestructure.mappers.ActivoMapper;
import org.example.assets.infraestructure.mappers.CategoriaMapper;
import org.example.assets.infraestructure.repository.ActivoRepository;
import org.example.assets.infraestructure.repository.CategoriaRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;

@Component
public class ActivoRepositoryAdapter implements ActivoRepositoryPort {

    private final ActivoRepository activoRepository;
    private final CategoriaRepository categoriaRepository;

    public ActivoRepositoryAdapter(ActivoRepository activoRepository, CategoriaRepository categoriaRepository) {
        this.activoRepository = activoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    @Override
    public Mono<Activo> guardar(Activo activo) {
        return activoRepository.save(ActivoMapper.toEntity(activo))
                .map(guardado -> ActivoMapper.toDomain(guardado, activo.getCategoria()));
    }

    @Override
    public Mono<Activo> buscarPorId(Long id) {
        return activoRepository.findById(id).flatMap(this::conCategoria);
    }

    @Override
    public Mono<Activo> buscarPorIdConBloqueo(Long id) {
        return activoRepository.findByIdForUpdate(id).flatMap(this::conCategoria);
    }

    @Override
    public Mono<Activo> buscarPorCodigoInventario(String codigoInventario) {
        return activoRepository.findByCodigoInventario(codigoInventario).flatMap(this::conCategoria);
    }

    @Override
    public Mono<Activo> buscarPorNumeroSerie(String numeroSerie) {
        return activoRepository.findByNumeroSerie(numeroSerie).flatMap(this::conCategoria);
    }

    @Override
    public Flux<Activo> listarTodos() {
        return Relaciones.completar(activoRepository.findAllByOrderByIdDesc(), this::conCategorias);
    }

    @Override
    public Flux<Activo> listarPorEstado(EstadoActivo estado) {
        return Relaciones.completar(activoRepository.findByEstadoOrderByIdDesc(estado), this::conCategorias);
    }

    @Override
    public Mono<Boolean> existePorCategoriaId(Long categoriaId) {
        return activoRepository.existsByCategoriaId(categoriaId);
    }

    @Override
    public Mono<Void> eliminar(Long id) {
        return activoRepository.deleteById(id);
    }

    /** Para los adapters que muestran el activo dentro de otro registro. */
    Flux<Activo> buscarPorIds(Collection<Long> ids) {
        return Relaciones.completar(activoRepository.findAllById(ids), this::conCategorias);
    }

    private Mono<Activo> conCategoria(ActivoEntity entity) {
        return conCategorias(List.of(entity)).next();
    }

    private Flux<Activo> conCategorias(List<ActivoEntity> entities) {
        return categoriaRepository.findAllById(Relaciones.ids(entities, ActivoEntity::getCategoriaId))
                .collectMap(CategoriaEntity::getId, CategoriaMapper::toDomain)
                .flatMapMany(categorias -> Flux.fromIterable(entities)
                        .map(entity -> ActivoMapper.toDomain(entity, categorias.get(entity.getCategoriaId()))));
    }
}
