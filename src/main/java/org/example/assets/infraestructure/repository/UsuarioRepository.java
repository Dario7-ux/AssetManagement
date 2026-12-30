package org.example.assets.infraestructure.repository;

import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsuarioRepository extends ReactiveCrudRepository<UsuarioEntity, Long> {

    Mono<UsuarioEntity> findByUsername(String username);

    Mono<UsuarioEntity> findByEmail(String email);

    Flux<UsuarioEntity> findAllByOrderByIdDesc();

    Mono<Boolean> existsByEmpleadoId(Long empleadoId);

    Mono<Boolean> existsByEmpleadoIdAndIdNot(Long empleadoId, Long id);
}
