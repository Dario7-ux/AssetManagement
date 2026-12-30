package org.example.assets.infraestructure.repository;

import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.EstadoActivo;
import org.example.assets.infraestructure.entities.ActivoEntity;
import org.example.assets.infraestructure.mappers.ActivoMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class ActivoRepositoryAdapter implements ActivoRepositoryPort {

    private final ActivoJpaRepository activoJpaRepository;
    private final CategoriaJpaRepository categoriaJpaRepository;

    public ActivoRepositoryAdapter(ActivoJpaRepository activoJpaRepository,
                                   CategoriaJpaRepository categoriaJpaRepository) {
        this.activoJpaRepository = activoJpaRepository;
        this.categoriaJpaRepository = categoriaJpaRepository;
    }

    /** Transaccional para que la categoría se pueda leer también fuera del hilo de la petición. */
    @Override
    @Transactional
    public Activo guardar(Activo activo) {
        ActivoEntity entity = ActivoMapper.toEntity(activo);
        if (activo.getCategoria() != null && activo.getCategoria().getId() != null) {
            entity.setCategoria(categoriaJpaRepository.getReferenceById(activo.getCategoria().getId()));
        }
        ActivoEntity guardado = activoJpaRepository.save(entity);
        return ActivoMapper.toDomain(guardado);
    }

    @Override
    public Optional<Activo> buscarPorId(Long id) {
        return activoJpaRepository.findById(id)
                .map(ActivoMapper::toDomain);
    }

    @Override
    public Optional<Activo> buscarPorCodigoInventario(String codigoInventario) {
        return activoJpaRepository.findByCodigoInventario(codigoInventario)
                .map(ActivoMapper::toDomain);
    }

    @Override
    public Optional<Activo> buscarPorNumeroSerie(String numeroSerie) {
        return activoJpaRepository.findByNumeroSerie(numeroSerie)
                .map(ActivoMapper::toDomain);
    }

    @Override
    public List<Activo> listarTodos() {
        return activoJpaRepository.findAll().stream()
                .map(ActivoMapper::toDomain)
                .sorted(Comparator.comparing(Activo::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public List<Activo> listarPorEstado(EstadoActivo estado) {
        return activoJpaRepository.findByEstado(estado).stream()
                .map(ActivoMapper::toDomain)
                .sorted(Comparator.comparing(Activo::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public boolean existePorCategoriaId(Long categoriaId) {
        return activoJpaRepository.existsByCategoriaId(categoriaId);
    }

    @Override
    public Optional<Activo> buscarPorIdConBloqueo(Long id) {
        return activoJpaRepository.findByIdForUpdate(id).map(ActivoMapper::toDomain);
    }

    @Override
    public void eliminar(Long id) {
        activoJpaRepository.deleteById(id);
    }
}
