package org.example.assets.infraestructure.repository;

import org.example.assets.domain.models.EstadoAsignacion;
import org.example.assets.infraestructure.entities.AsignacionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AsignacionJpaRepository extends JpaRepository<AsignacionEntity, Long> {

    Optional<AsignacionEntity> findByActivoIdAndEstadoAsignacion(Long activoId, EstadoAsignacion estado);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from AsignacionEntity a where a.id = :id")
    Optional<AsignacionEntity> findByIdForUpdate(@Param("id") Long id);

    boolean existsByActivoId(Long activoId);

    boolean existsByGestorId(Long gestorId);

    List<AsignacionEntity> findByActivoId(Long activoId);

    List<AsignacionEntity> findByEmpleadoId(Long empleadoId);
}
