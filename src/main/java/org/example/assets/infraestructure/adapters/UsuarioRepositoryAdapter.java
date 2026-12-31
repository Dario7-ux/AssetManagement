package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.UsuarioOut;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.example.assets.infraestructure.mappers.UsuarioMapper;
import org.example.assets.infraestructure.repository.UsuarioRepository;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.List;

@Component
public class UsuarioRepositoryAdapter implements UsuarioOut {

    private final UsuarioRepository usuarioRepository;
    private final EmpleadoRepositoryAdapter empleados;

    public UsuarioRepositoryAdapter(UsuarioRepository usuarioRepository, EmpleadoRepositoryAdapter empleados) {
        this.usuarioRepository = usuarioRepository;
        this.empleados = empleados;
    }

    @Override
    public Mono<Usuario> guardar(Usuario usuario) {
        return usuarioRepository.save(UsuarioMapper.toEntity(usuario))
                .map(guardado -> UsuarioMapper.toDomain(guardado, usuario.getEmpleado()));
    }

    @Override
    public Mono<Usuario> buscarPorUsername(String username) {
        return usuarioRepository.findByUsername(username).flatMap(this::conEmpleado);
    }

    @Override
    public Mono<Boolean> existeOtroConUsername(String username, Long id) {
        return usuarioRepository.existsByUsernameIgnoreCaseAndIdNot(username, idOInexistente(id));
    }

    @Override
    public Mono<Boolean> existeOtroConEmail(String email, Long id) {
        return usuarioRepository.existsByEmailIgnoreCaseAndIdNot(email, idOInexistente(id));
    }

    private static Long idOInexistente(Long id) {
        return id != null ? id : -1L;
    }

    @Override
    public Mono<Usuario> buscarPorId(Long id) {
        return usuarioRepository.findById(id).flatMap(this::conEmpleado);
    }

    @Override
    public Flux<Usuario> listarTodos() {
        return Relaciones.completar(usuarioRepository.findAllByOrderByIdDesc(), this::conEmpleados);
    }

    @Override
    public Mono<Boolean> existePorEmpleadoId(Long empleadoId) {
        return usuarioRepository.existsByEmpleadoId(empleadoId);
    }

    @Override
    public Mono<Boolean> existePorEmpleadoIdExcluyendoUsuario(Long empleadoId, Long usuarioId) {
        return usuarioRepository.existsByEmpleadoIdAndIdNot(empleadoId, usuarioId);
    }

    @Override
    public Mono<Void> eliminar(Long id) {
        return usuarioRepository.deleteById(id);
    }

    /** Para los adapters que muestran el usuario dentro de otro registro. */
    Flux<Usuario> buscarPorIds(Collection<Long> ids) {
        return Relaciones.completar(usuarioRepository.findAllById(ids), this::conEmpleados);
    }

    private Mono<Usuario> conEmpleado(UsuarioEntity entity) {
        return conEmpleados(List.of(entity)).next();
    }

    private Flux<Usuario> conEmpleados(List<UsuarioEntity> entities) {
        return empleados.buscarPorIds(Relaciones.ids(entities, UsuarioEntity::getEmpleadoId))
                .collectMap(Empleado::getId)
                .flatMapMany(porId -> Flux.fromIterable(entities)
                        .map(entity -> UsuarioMapper.toDomain(entity, porId.get(entity.getEmpleadoId()))));
    }
}
