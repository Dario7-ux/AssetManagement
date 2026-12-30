package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.MantenimientoRepositoryPort;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.entities.MantenimientoEntity;
import org.example.assets.infraestructure.mappers.MantenimientoMapper;
import org.example.assets.infraestructure.repository.MantenimientoRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
public class MantenimientoRepositoryAdapter implements MantenimientoRepositoryPort {

    private final MantenimientoRepository mantenimientoRepository;
    private final ActivoRepositoryAdapter activos;
    private final EmpleadoRepositoryAdapter empleados;
    private final UsuarioRepositoryAdapter usuarios;

    public MantenimientoRepositoryAdapter(MantenimientoRepository mantenimientoRepository,
                                          ActivoRepositoryAdapter activos, EmpleadoRepositoryAdapter empleados,
                                          UsuarioRepositoryAdapter usuarios) {
        this.mantenimientoRepository = mantenimientoRepository;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
    }

    @Override
    public Mono<Mantenimiento> guardar(Mantenimiento mantenimiento) {
        return mantenimientoRepository.save(MantenimientoMapper.toEntity(mantenimiento))
                .map(guardado -> MantenimientoMapper.toDomain(guardado,
                        mantenimiento.getActivo(), mantenimiento.getEmpleado(), mantenimiento.getUsuario()));
    }

    @Override
    public Mono<Mantenimiento> buscarPorId(Long id) {
        return mantenimientoRepository.findById(id)
                .flatMap(entity -> conRelaciones(List.of(entity)).next());
    }

    @Override
    public Flux<Mantenimiento> listarTodos() {
        return Relaciones.completar(mantenimientoRepository.findAllByOrderByIdDesc(), this::conRelaciones);
    }

    @Override
    public Flux<Mantenimiento> listarPorEmpleado(Long empleadoId) {
        return Relaciones.completar(
                mantenimientoRepository.findByEmpleadoIdOrderByIdDesc(empleadoId), this::conRelaciones);
    }

    @Override
    public Mono<Boolean> existeNoResueltoPorActivo(Long activoId) {
        return mantenimientoRepository.existsByActivoIdAndEstadoNot(activoId, EstadoMantenimiento.RESUELTO);
    }

    @Override
    public Mono<Boolean> existePorActivo(Long activoId) {
        return mantenimientoRepository.existsByActivoId(activoId);
    }

    @Override
    public Mono<Boolean> existePorEmpleado(Long empleadoId) {
        return mantenimientoRepository.existsByEmpleadoId(empleadoId);
    }

    @Override
    public Mono<Boolean> existePorUsuario(Long usuarioId) {
        return mantenimientoRepository.existsByUsuarioId(usuarioId);
    }

    private Flux<Mantenimiento> conRelaciones(List<MantenimientoEntity> entities) {
        return activos.buscarPorIds(Relaciones.ids(entities, MantenimientoEntity::getActivoId)).collectMap(Activo::getId)
                .flatMapMany(activo -> empleados.buscarPorIds(Relaciones.ids(entities, MantenimientoEntity::getEmpleadoId))
                        .collectMap(Empleado::getId)
                        .flatMapMany(empleado -> usuarios.buscarPorIds(Relaciones.ids(entities, MantenimientoEntity::getUsuarioId))
                                .collectMap(Usuario::getId)
                                .flatMapMany(usuario -> Flux.fromIterable(entities)
                                        .map(entity -> MantenimientoMapper.toDomain(entity,
                                                activo.get(entity.getActivoId()),
                                                empleado.get(entity.getEmpleadoId()),
                                                usuario.get(entity.getUsuarioId()))))));
    }
}
