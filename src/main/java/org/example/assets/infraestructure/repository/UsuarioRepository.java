package org.example.assets.infraestructure.repository;

import org.springframework.data.r2dbc.repository.Query;
import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsuarioRepository extends ReactiveCrudRepository<UsuarioEntity, Long> {

    Mono<UsuarioEntity> findByUsername(String username);

    Flux<UsuarioEntity> findByUsernameIgnoreCase(String username);

    Mono<Boolean> existsByUsernameIgnoreCaseAndIdNot(String username, Long id);

    Mono<Boolean> existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    /** Hay al menos un administrador que puede entrar al sistema. */
    @Query("""
            SELECT EXISTS (
                SELECT 1 FROM usuarios u
                LEFT JOIN empleados e ON e.id = u.empleado_id
                WHERE u.activo AND UPPER(u.rol) IN ('ADMIN', 'ROLE_ADMIN') AND COALESCE(e.activo, TRUE))
            """)
    Mono<Boolean> existeAdministradorActivo();

    Flux<UsuarioEntity> findAllByOrderByIdDesc();

    Mono<Boolean> existsByEmpleadoId(Long empleadoId);

    Mono<Boolean> existsByEmpleadoIdAndIdNot(Long empleadoId, Long id);
}
