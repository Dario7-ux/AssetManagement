package org.example.assets.infraestructure.repository;

import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.infraestructure.entities.MantenimientoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MantenimientoJpaRepository extends JpaRepository<MantenimientoEntity, Long> {
    List<MantenimientoEntity> findByEmpleadoId(Long empleadoId);
    boolean existsByActivoIdAndEstadoNot(Long activoId, EstadoMantenimiento estado);
    boolean existsByActivoId(Long activoId);
    boolean existsByEmpleadoId(Long empleadoId);
    boolean existsByUsuarioId(Long usuarioId);
}
