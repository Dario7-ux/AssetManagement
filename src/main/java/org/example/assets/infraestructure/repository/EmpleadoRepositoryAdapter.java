package org.example.assets.infraestructure.repository;

import org.example.assets.application.ports.out.EmpleadoOut;
import org.example.assets.domain.models.Empleado;
import org.example.assets.infraestructure.mappers.EmpleadoMapper;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class EmpleadoRepositoryAdapter implements EmpleadoOut {
    private final EmpleadoJpaRepository repository;
    private final DepartamentoJpaRepository departamentos;

    public EmpleadoRepositoryAdapter(EmpleadoJpaRepository repository, DepartamentoJpaRepository departamentos) {
        this.repository = repository;
        this.departamentos = departamentos;
    }

    @Override
    public Empleado guardar(Empleado empleado) {
        var entity = EmpleadoMapper.toEntity(empleado);
        if (empleado.getDepartamentoId() != null) {
            entity.setDepartamento(departamentos.getReferenceById(empleado.getDepartamentoId()));
        }
        return EmpleadoMapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<Empleado> buscarPorId(Long id) {
        return repository.findById(id).map(EmpleadoMapper::toDomain);
    }

    @Override
    public Optional<Empleado> buscarPorCedula(String cedula) {
        return repository.findByCedula(cedula).map(EmpleadoMapper::toDomain);
    }

    @Override
    public boolean existePorId(Long id) {
        return repository.existsById(id);
    }

    @Override
    public List<Empleado> listarActivos() {
        return repository.findByActivoTrue().stream().map(EmpleadoMapper::toDomain).sorted(Comparator.comparing(Empleado::getId, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
    }

    @Override
    public void eliminar(Long id) {
        repository.deleteById(id);
    }

    @Override
    public boolean existePorDepartamento(Long departamentoId) {
        return repository.existsByDepartamentoId(departamentoId);
    }
}
