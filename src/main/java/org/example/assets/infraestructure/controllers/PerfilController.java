package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.PerfilUpdateRequest;
import org.example.assets.infraestructure.controllers.dtos.UsuarioResponse;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.example.assets.infraestructure.securite.UsuarioActualService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/perfil")
@SecurityRequirement(name = "BearerAuth")
public class PerfilController {
    private final UsuarioIn usuarios;
    private final UsuarioActualService usuarioActual;

    public PerfilController(UsuarioIn usuarios, UsuarioActualService usuarioActual) {
        this.usuarios = usuarios;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping
    public Mono<ResponseEntity<ActionResponse<UsuarioResponse>>> consultar() {
        return usuarioActual.obtener()
                .map(usuario -> ResponseEntity.ok(ActionResponse.ok("Perfil obtenido",
                        DtoMapper.toUsuarioResponse(usuario))));
    }

    @PutMapping
    public Mono<ResponseEntity<ActionResponse<UsuarioResponse>>> actualizar(@Valid @RequestBody PerfilUpdateRequest request) {
        return usuarioActual.obtener()
                .flatMap(actual -> usuarios.actualizarPerfil(actual.getUsername(), request.getUsername(),
                        request.getEmail(), request.getPassword(), request.getNombres(), request.getApellidos()))
                .map(actualizado -> ResponseEntity.ok(ActionResponse.ok("Perfil actualizado",
                        DtoMapper.toUsuarioResponse(actualizado))));
    }
}
