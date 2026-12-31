package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.DepartamentoRepositoryPort;
import org.example.assets.domain.models.Departamento;
import org.example.assets.infraestructure.mappers.DepartamentoMapper;
import org.example.assets.infraestructure.repository.DepartamentoRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
public class DepartamentoRepositoryAdapter implements DepartamentoRepositoryPort {

    private final DepartamentoRepository departamentoRepository;

    public DepartamentoRepositoryAdapter(DepartamentoRepository departamentoRepository) {
        this.departamentoRepository = departamentoRepository;
    }

    @Override
    public Mono<Departamento> guardar(Departamento departamento) {
        return departamentoRepository.save(DepartamentoMapper.toEntity(departamento))
                .map(DepartamentoMapper::toDomain);
    }

    @Override
    public Mono<Departamento> buscarPorId(Long id) {
        return departamentoRepository.findById(id)
                .map(DepartamentoMapper::toDomain);
    }

    @Override
    public Mono<Departamento> buscarPorIdConBloqueo(Long id) {
        return departamentoRepository.findByIdForUpdate(id)
                .map(DepartamentoMapper::toDomain);
    }

    @Override
    public Mono<Departamento> buscarPorCodigo(String codigo) {
        return departamentoRepository.findByCodigo(codigo)
                .map(DepartamentoMapper::toDomain);
    }

    @Override
    public Mono<Departamento> buscarPorNombre(String nombre) {
        return departamentoRepository.findByNombre(nombre)
                .map(DepartamentoMapper::toDomain);
    }

    @Override
    public Flux<Departamento> listarTodos() {
        return departamentoRepository.findAllByOrderByIdDesc()
                .map(DepartamentoMapper::toDomain);
    }

    @Override
    public Mono<Void> eliminar(Long id) {
        return departamentoRepository.deleteById(id);
    }
}
