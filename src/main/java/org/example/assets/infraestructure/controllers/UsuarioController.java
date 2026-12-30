package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.domain.models.Rol;
import org.example.assets.domain.models.Usuario;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.UsuarioRequest;
import org.example.assets.infraestructure.controllers.dtos.UsuarioResponse;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@Tag(name = "Usuarios", description = "Gestion administrativa de usuarios (Requiere rol ADMIN)")
@SecurityRequirement(name = "BearerAuth")
public class UsuarioController {

    private final UsuarioIn usuarioIn;

    public UsuarioController(UsuarioIn usuarioIn) {
        this.usuarioIn = usuarioIn;
    }

    @PostMapping
    @Operation(summary = "Registrar nuevo usuario", description = "Crea un nuevo usuario con credenciales y rol")
    public Mono<ResponseEntity<ActionResponse<UsuarioResponse>>> registrar(@Valid @RequestBody UsuarioRequest request) {
        Usuario nuevo = toDomain(request);
        return usuarioIn.registrar(nuevo)
                .map(guardado -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ActionResponse.ok("Usuario registrado exitosamente", DtoMapper.toUsuarioResponse(guardado))));
    }

    @GetMapping
    @Operation(summary = "Listar todos los usuarios", description = "Retorna el listado de usuarios del sistema")
    public Mono<ResponseEntity<ActionResponse<List<UsuarioResponse>>>> listarTodos() {
        return usuarioIn.listarTodos()
                .map(DtoMapper::toUsuarioResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Listado de usuarios obtenido", listado)));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar usuario por ID", description = "Obtiene el detalle de un usuario por su identificador")
    public Mono<ResponseEntity<ActionResponse<UsuarioResponse>>> buscarPorId(@PathVariable Long id) {
        return usuarioIn.buscarPorId(id)
                .map(usuario -> ResponseEntity.ok(ActionResponse.ok("Usuario encontrado", DtoMapper.toUsuarioResponse(usuario))));
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<ActionResponse<UsuarioResponse>>> actualizar(
            @PathVariable Long id, @Valid @RequestBody UsuarioRequest request) {
        Usuario cambios = toDomain(request);
        // Si no se envía "activo" se conserva el valor actual.
        Mono<Boolean> activo = request.getActivo() != null
                ? Mono.just(request.getActivo())
                : usuarioIn.buscarPorId(id).map(Usuario::isActivo);
        return activo.doOnNext(cambios::setActivo)
                .flatMap(valor -> usuarioIn.actualizar(id, cambios))
                .map(actualizado -> ResponseEntity.ok(ActionResponse.ok("Usuario actualizado",
                        DtoMapper.toUsuarioResponse(actualizado))));
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<ActionResponse<Void>>> eliminar(@PathVariable Long id) {
        return usuarioIn.eliminar(id)
                .then(Mono.fromSupplier(() -> ResponseEntity.ok(ActionResponse.ok("Usuario eliminado", null))));
    }

    private Usuario toDomain(UsuarioRequest request) {
        if (request.getRol() == null || request.getRol().isBlank()) {
            throw new DatoInvalidoException("El rol es obligatorio");
        }
        Rol rol;
        try {
            rol = Rol.valueOf(request.getRol().trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            throw new DatoInvalidoException("El rol debe ser ADMIN, GESTOR o EMPLEADO");
        }
        Usuario usuario = Usuario.nuevo(request.getUsername(), request.getPassword(), rol);
        usuario.setEmail(request.getEmail());
        if (request.getEmpleadoId() != null) {
            Empleado empleado = new Empleado();
            empleado.setId(request.getEmpleadoId());
            usuario.setEmpleado(empleado);
        }
        if (request.getActivo() != null) usuario.setActivo(request.getActivo());
        return usuario;
    }
}
