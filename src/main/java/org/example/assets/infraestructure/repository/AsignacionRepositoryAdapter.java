package org.example.assets.infraestructure.repository;

import org.example.assets.application.ports.out.AsignacionRepositoryPort;
import org.example.assets.domain.models.Asignacion;
import org.example.assets.domain.models.EstadoAsignacion;
import org.example.assets.infraestructure.entities.AsignacionEntity;
import org.example.assets.infraestructure.mappers.AsignacionMapper;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class AsignacionRepositoryAdapter implements AsignacionRepositoryPort {

    private final AsignacionJpaRepository asignacionJpaRepository;
    private final ActivoJpaRepository activos;
    private final EmpleadoJpaRepository empleados;
    private final UsuarioJpaRepository usuarios;

    public AsignacionRepositoryAdapter(AsignacionJpaRepository asignacionJpaRepository,
                                       ActivoJpaRepository activos, EmpleadoJpaRepository empleados,
                                       UsuarioJpaRepository usuarios) {
        this.asignacionJpaRepository = asignacionJpaRepository;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
    }

    @Override
    public Asignacion guardar(Asignacion asignacion) {
        AsignacionEntity entity = AsignacionMapper.toEntity(asignacion);
        entity.setActivo(activos.getReferenceById(asignacion.getActivo().getId()));
        entity.setEmpleado(empleados.getReferenceById(asignacion.getEmpleado().getId()));
        entity.setGestor(usuarios.getReferenceById(asignacion.getGestor().getId()));
        AsignacionEntity guardado = asignacionJpaRepository.save(entity);
        return AsignacionMapper.toDomain(guardado);
    }

    @Override
    public Optional<Asignacion> buscarPorId(Long id) {
        return asignacionJpaRepository.findById(id)
                .map(AsignacionMapper::toDomain);
    }

    @Override
    public Optional<Asignacion> buscarPorIdConBloqueo(Long id) {
        return asignacionJpaRepository.findByIdForUpdate(id).map(AsignacionMapper::toDomain);
    }

    @Override
    public Optional<Asignacion> buscarActivaPorActivoId(Long activoId) {
        return asignacionJpaRepository.findByActivoIdAndEstadoAsignacion(activoId, EstadoAsignacion.ACTIVA)
                .map(AsignacionMapper::toDomain);
    }

    @Override
    public boolean existePorActivo(Long activoId) {
        return asignacionJpaRepository.existsByActivoId(activoId);
    }

    @Override
    public boolean existePorGestor(Long gestorId) {
        return asignacionJpaRepository.existsByGestorId(gestorId);
    }

    @Override
    public List<Asignacion> listarTodas() {
        return asignacionJpaRepository.findAll().stream()
                .map(AsignacionMapper::toDomain)
                .sorted(Comparator.comparing(Asignacion::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public List<Asignacion> listarPorActivoId(Long activoId) {
        return asignacionJpaRepository.findByActivoId(activoId).stream()
                .map(AsignacionMapper::toDomain)
                .sorted(Comparator.comparing(Asignacion::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public List<Asignacion> listarPorEmpleadoId(Long empleadoId) {
        return asignacionJpaRepository.findByEmpleadoId(empleadoId).stream()
                .map(AsignacionMapper::toDomain)
                .sorted(Comparator.comparing(Asignacion::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public BigDecimal sumarCostoActivasPorDepartamento(Long departamentoId) {
        BigDecimal total = asignacionJpaRepository
                .sumCostoByDepartamentoAndEstado(departamentoId, EstadoAsignacion.ACTIVA);
        return total != null ? total : BigDecimal.ZERO;
    }
}
