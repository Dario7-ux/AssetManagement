package org.example.assets.infraestructure.repository;

import org.example.assets.infraestructure.entities.EmpleadoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmpleadoJpaRepository extends JpaRepository<EmpleadoEntity, Long> {
    List<EmpleadoEntity> findByActivoTrue();
    Optional<EmpleadoEntity> findByCedula(String cedula);
    boolean existsByDepartamentoId(Long departamentoId);
}
