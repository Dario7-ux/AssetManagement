package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Usuario;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsuarioOut {

    Mono<Usuario> guardar(Usuario usuario);

    Mono<Usuario> buscarPorUsername(String username);

    /** Busca otra cuenta con ese username sin distinguir mayúsculas. {@code id} es la cuenta que se edita, o nulo. */
    Mono<Boolean> existeOtroConUsername(String username, Long id);

    Mono<Boolean> existeOtroConEmail(String email, Long id);

    Mono<Usuario> buscarPorId(Long id);

    Flux<Usuario> listarTodos();

    Mono<Boolean> existePorEmpleadoId(Long empleadoId);

    Mono<Boolean> existePorEmpleadoIdExcluyendoUsuario(Long empleadoId, Long usuarioId);

    Mono<Void> eliminar(Long id);
}
