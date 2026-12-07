package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Usuario;

import java.util.List;

public interface UsuarioIn {

    Usuario registrar(Usuario usuario);

    Usuario actualizar(Long id, Usuario usuario);

    Usuario actualizarPerfil(String usernameActual, String username, String email,
                             String password, String nombres, String apellidos);

    void eliminar(Long id);

    Usuario buscarPorUsername(String username);

    Usuario buscarPorId(Long id);

    List<Usuario> listarTodos();
}
