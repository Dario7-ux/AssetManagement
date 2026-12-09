package org.example.assets.infraestructure.repository;

import org.example.assets.application.ports.out.UsuarioOut;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.example.assets.infraestructure.mappers.UsuarioMapper;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Component
public class UsuarioRepositoryAdapter implements UsuarioOut {

    private final UsuarioJpaRepository usuarioJpaRepository;
    private final EmpleadoJpaRepository empleadoJpaRepository;

    public UsuarioRepositoryAdapter(UsuarioJpaRepository usuarioJpaRepository,
                                    EmpleadoJpaRepository empleadoJpaRepository) {
        this.usuarioJpaRepository = usuarioJpaRepository;
        this.empleadoJpaRepository = empleadoJpaRepository;
    }

    @Override
    public Usuario guardar(Usuario usuario) {
        UsuarioEntity entity = UsuarioMapper.toEntity(usuario);
        if (usuario.getEmpleado() != null && usuario.getEmpleado().getId() != null) {
            entity.setEmpleado(empleadoJpaRepository.getReferenceById(usuario.getEmpleado().getId()));
        }
        UsuarioEntity guardado = usuarioJpaRepository.save(entity);
        return UsuarioMapper.toDomain(guardado);
    }

    @Override
    public Optional<Usuario> buscarPorUsername(String username) {
        return usuarioJpaRepository.findByUsername(username)
                .map(UsuarioMapper::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorEmail(String email) {
        return usuarioJpaRepository.findByEmail(email).map(UsuarioMapper::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return usuarioJpaRepository.findById(id)
                .map(UsuarioMapper::toDomain);
    }

    @Override
    public List<Usuario> listarTodos() {
        return usuarioJpaRepository.findAll().stream()
                .map(UsuarioMapper::toDomain)
                .sorted(Comparator.comparing(Usuario::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    @Override
    public boolean existePorEmpleadoId(Long empleadoId) {
        return usuarioJpaRepository.existsByEmpleadoId(empleadoId);
    }

    @Override
    public boolean existePorEmpleadoIdExcluyendoUsuario(Long empleadoId, Long usuarioId) {
        return usuarioJpaRepository.existsByEmpleadoIdAndIdNot(empleadoId, usuarioId);
    }

    @Override
    public void eliminar(Long id) {
        usuarioJpaRepository.deleteById(id);
    }
}
