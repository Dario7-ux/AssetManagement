package org.example.assets.infraestructure.repository;

import org.example.assets.application.ports.out.MantenimientoRepositoryPort;
import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.infraestructure.mappers.MantenimientoMapper;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class MantenimientoRepositoryAdapter implements MantenimientoRepositoryPort {
    private final MantenimientoJpaRepository repository;
    private final ActivoJpaRepository activos;
    private final EmpleadoJpaRepository empleados;
    private final UsuarioJpaRepository usuarios;

    public MantenimientoRepositoryAdapter(MantenimientoJpaRepository repository, ActivoJpaRepository activos,
                                          EmpleadoJpaRepository empleados, UsuarioJpaRepository usuarios) {
        this.repository = repository;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
    }

    @Override
    public Mantenimiento guardar(Mantenimiento mantenimiento) {
        var entity = MantenimientoMapper.toEntity(mantenimiento);
        entity.setActivo(activos.getReferenceById(mantenimiento.getActivo().getId()));
        entity.setEmpleado(empleados.getReferenceById(mantenimiento.getEmpleado().getId()));
        if (mantenimiento.getUsuario() != null) {
            entity.setUsuario(usuarios.getReferenceById(mantenimiento.getUsuario().getId()));
        }
        return MantenimientoMapper.toDomain(repository.save(entity));
    }

    @Override
    public Optional<Mantenimiento> buscarPorId(Long id) {
        return repository.findById(id).map(MantenimientoMapper::toDomain);
    }

    @Override
    public List<Mantenimiento> listarTodos() {
        return repository.findAll().stream().map(MantenimientoMapper::toDomain).sorted(Comparator.comparing(Mantenimiento::getId, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
    }

    @Override
    public List<Mantenimiento> listarPorEmpleado(Long empleadoId) {
        return repository.findByEmpleadoId(empleadoId).stream().map(MantenimientoMapper::toDomain).sorted(Comparator.comparing(Mantenimiento::getId, Comparator.nullsLast(Comparator.reverseOrder()))).toList();
    }

    @Override
    public boolean existeNoResueltoPorActivo(Long activoId) {
        return repository.existsByActivoIdAndEstadoNot(activoId, EstadoMantenimiento.RESUELTO);
    }

    @Override
    public boolean existePorActivo(Long activoId) {
        return repository.existsByActivoId(activoId);
    }

    @Override
    public boolean existePorEmpleado(Long empleadoId) {
        return repository.existsByEmpleadoId(empleadoId);
    }

    @Override
    public boolean existePorUsuario(Long usuarioId) {
        return repository.existsByUsuarioId(usuarioId);
    }
}
