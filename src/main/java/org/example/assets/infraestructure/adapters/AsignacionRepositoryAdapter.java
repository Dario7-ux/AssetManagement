package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.AsignacionRepositoryPort;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Asignacion;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.EstadoAsignacion;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.entities.AsignacionEntity;
import org.example.assets.infraestructure.mappers.AsignacionMapper;
import org.example.assets.infraestructure.repository.AsignacionRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;

@Component
public class AsignacionRepositoryAdapter implements AsignacionRepositoryPort {

    private final AsignacionRepository asignacionRepository;
    private final ActivoRepositoryAdapter activos;
    private final EmpleadoRepositoryAdapter empleados;
    private final UsuarioRepositoryAdapter usuarios;

    public AsignacionRepositoryAdapter(AsignacionRepository asignacionRepository, ActivoRepositoryAdapter activos,
                                       EmpleadoRepositoryAdapter empleados, UsuarioRepositoryAdapter usuarios) {
        this.asignacionRepository = asignacionRepository;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
    }

    @Override
    public Mono<Asignacion> guardar(Asignacion asignacion) {
        return asignacionRepository.save(AsignacionMapper.toEntity(asignacion))
                .map(guardada -> AsignacionMapper.toDomain(guardada,
                        asignacion.getActivo(), asignacion.getEmpleado(), asignacion.getGestor()));
    }

    @Override
    public Mono<Asignacion> buscarPorId(Long id) {
        return asignacionRepository.findById(id).flatMap(this::conRelaciones);
    }

    @Override
    public Mono<Asignacion> buscarPorIdConBloqueo(Long id) {
        return asignacionRepository.findByIdForUpdate(id).flatMap(this::conRelaciones);
    }

    @Override
    public Mono<Asignacion> buscarActivaPorActivoId(Long activoId) {
        return asignacionRepository.findByActivoIdAndEstadoAsignacion(activoId, EstadoAsignacion.ACTIVA)
                .flatMap(this::conRelaciones);
    }

    @Override
    public Mono<Boolean> existePorActivo(Long activoId) {
        return asignacionRepository.existsByActivoId(activoId);
    }

    @Override
    public Mono<Boolean> existePorGestor(Long gestorId) {
        return asignacionRepository.existsByGestorId(gestorId);
    }

    @Override
    public Flux<Asignacion> listarTodas() {
        return Relaciones.completar(asignacionRepository.findAllByOrderByIdDesc(), this::conRelaciones);
    }

    @Override
    public Flux<Asignacion> listarPorActivoId(Long activoId) {
        return Relaciones.completar(asignacionRepository.findByActivoIdOrderByIdDesc(activoId), this::conRelaciones);
    }

    @Override
    public Flux<Asignacion> listarPorEmpleadoId(Long empleadoId) {
        return Relaciones.completar(asignacionRepository.findByEmpleadoIdOrderByIdDesc(empleadoId), this::conRelaciones);
    }

    @Override
    public Mono<BigDecimal> sumarCostoActivasPorDepartamento(Long departamentoId) {
        return asignacionRepository.sumarCostoActivasPorDepartamento(departamentoId);
    }

    private Mono<Asignacion> conRelaciones(AsignacionEntity entity) {
        return conRelaciones(List.of(entity)).next();
    }

    private Flux<Asignacion> conRelaciones(List<AsignacionEntity> entities) {
        return activos.buscarPorIds(Relaciones.ids(entities, AsignacionEntity::getActivoId)).collectMap(Activo::getId)
                .flatMapMany(activo -> empleados.buscarPorIds(Relaciones.ids(entities, AsignacionEntity::getEmpleadoId))
                        .collectMap(Empleado::getId)
                        .flatMapMany(empleado -> usuarios.buscarPorIds(Relaciones.ids(entities, AsignacionEntity::getGestorId))
                                .collectMap(Usuario::getId)
                                .flatMapMany(gestor -> Flux.fromIterable(entities)
                                        .map(entity -> AsignacionMapper.toDomain(entity,
                                                activo.get(entity.getActivoId()),
                                                empleado.get(entity.getEmpleadoId()),
                                                gestor.get(entity.getGestorId()))))));
    }
}
