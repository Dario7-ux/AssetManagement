package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.EmpleadoOut;
import org.example.assets.domain.models.Empleado;
import org.example.assets.infraestructure.entities.DepartamentoEntity;
import org.example.assets.infraestructure.entities.EmpleadoEntity;
import org.example.assets.infraestructure.mappers.DepartamentoMapper;
import org.example.assets.infraestructure.mappers.EmpleadoMapper;
import org.example.assets.infraestructure.repository.DepartamentoRepository;
import org.example.assets.infraestructure.repository.EmpleadoRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;

@Component
public class EmpleadoRepositoryAdapter implements EmpleadoOut {

    private final EmpleadoRepository empleadoRepository;
    private final DepartamentoRepository departamentoRepository;

    public EmpleadoRepositoryAdapter(EmpleadoRepository empleadoRepository,
                                     DepartamentoRepository departamentoRepository) {
        this.empleadoRepository = empleadoRepository;
        this.departamentoRepository = departamentoRepository;
    }

    @Override
    public Mono<Empleado> guardar(Empleado empleado) {
        return empleadoRepository.save(EmpleadoMapper.toEntity(empleado))
                .map(guardado -> EmpleadoMapper.toDomain(guardado, empleado.getDepartamento()));
    }

    @Override
    public Mono<Empleado> buscarPorId(Long id) {
        return empleadoRepository.findById(id).flatMap(this::conDepartamento);
    }

    @Override
    public Mono<Empleado> buscarPorCedula(String cedula) {
        return empleadoRepository.findByCedula(cedula).flatMap(this::conDepartamento);
    }

    @Override
    public Mono<Boolean> existePorId(Long id) {
        return empleadoRepository.existsById(id);
    }

    @Override
    public Flux<Empleado> listarActivos() {
        return Relaciones.completar(empleadoRepository.findByActivoTrueOrderByIdDesc(), this::conDepartamentos);
    }

    @Override
    public Flux<Empleado> listarTodos() {
        return Relaciones.completar(empleadoRepository.findAllByOrderByIdDesc(), this::conDepartamentos);
    }

    @Override
    public Mono<Void> eliminar(Long id) {
        return empleadoRepository.deleteById(id);
    }

    @Override
    public Mono<Boolean> existePorDepartamento(Long departamentoId) {
        return empleadoRepository.existsByDepartamentoId(departamentoId);
    }

    /** Para los adapters que muestran el empleado dentro de otro registro. */
    Flux<Empleado> buscarPorIds(Collection<Long> ids) {
        return Relaciones.completar(empleadoRepository.findAllById(ids), this::conDepartamentos);
    }

    private Mono<Empleado> conDepartamento(EmpleadoEntity entity) {
        return conDepartamentos(List.of(entity)).next();
    }

    private Flux<Empleado> conDepartamentos(List<EmpleadoEntity> entities) {
        return departamentoRepository.findAllById(Relaciones.ids(entities, EmpleadoEntity::getDepartamentoId))
                .collectMap(DepartamentoEntity::getId, DepartamentoMapper::toDomain)
                .flatMapMany(departamentos -> Flux.fromIterable(entities)
                        .map(entity -> EmpleadoMapper.toDomain(entity, departamentos.get(entity.getDepartamentoId()))));
    }
}
