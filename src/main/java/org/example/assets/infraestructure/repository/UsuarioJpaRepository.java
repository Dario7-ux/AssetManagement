package org.example.assets.infraestructure.repository;

import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;

@Repository
public interface UsuarioJpaRepository extends JpaRepository<UsuarioEntity, Long> {

    @EntityGraph(attributePaths = {"empleado", "empleado.departamento"})
    Optional<UsuarioEntity> findByUsername(String username);

    Optional<UsuarioEntity> findByEmail(String email);

    boolean existsByEmpleadoId(Long empleadoId);

    boolean existsByEmpleadoIdAndIdNot(Long empleadoId, Long id);
}
