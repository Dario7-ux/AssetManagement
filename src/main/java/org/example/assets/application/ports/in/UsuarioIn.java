package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Usuario;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface UsuarioIn {

    Mono<Usuario> registrar(Usuario usuario);

    Mono<Usuario> actualizar(Long id, Usuario usuario);

    Mono<Usuario> actualizarPerfil(String usernameActual, String username, String email,
                                   String password, String nombres, String apellidos);

    Mono<Void> eliminar(Long id);

    Mono<Usuario> buscarPorUsername(String username);

    Mono<Usuario> buscarPorId(Long id);

    Flux<Usuario> listarTodos();
}
