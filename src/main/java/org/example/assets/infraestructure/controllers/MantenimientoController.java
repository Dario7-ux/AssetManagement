package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.application.ports.in.MantenimientoUseCase;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.domain.models.Rol;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.controllers.dtos.*;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.example.assets.infraestructure.securite.UsuarioActualService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mantenimientos")
@SecurityRequirement(name = "BearerAuth")
public class MantenimientoController {
    private final MantenimientoUseCase mantenimientos;
    private final GestionarActivoUseCase activos;
    private final UsuarioActualService usuarioActual;

    public MantenimientoController(MantenimientoUseCase mantenimientos, GestionarActivoUseCase activos,
                                   UsuarioActualService usuarioActual) {
        this.mantenimientos = mantenimientos;
        this.activos = activos;
        this.usuarioActual = usuarioActual;
    }

    @PostMapping
    public Mono<ResponseEntity<ActionResponse<MantenimientoResponse>>> reportar(
            @Valid @RequestBody MantenimientoRequest request) {
        return usuarioActual.obtener()
                .flatMap(usuario -> empleadoReportante(usuario, request)
                        .flatMap(empleadoId -> mantenimientos.reportar(request.getActivoId(), empleadoId,
                                usuario.getId(), request.getTipo(), request.getDescripcion())))
                .map(reportado -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ActionResponse.ok("Mantenimiento reportado", toResponse(reportado))));
    }

    /** Un EMPLEADO reporta a su nombre y solo activos que tiene asignados. */
    private Mono<Long> empleadoReportante(Usuario usuario, MantenimientoRequest request) {
        if (usuario.getRol() != Rol.EMPLEADO) {
            return Mono.justOrEmpty(request.getEmpleadoId())
                    .switchIfEmpty(Mono.error(() ->
                            new DatoInvalidoException("Activo y empleado reportante son obligatorios")));
        }
        Long empleadoId = UsuarioActualService.empleadoId(usuario);
        return activos.estaAsignadoAEmpleado(request.getActivoId(), empleadoId)
                .filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.error(() -> new AccessDeniedException(
                        "Solo puede reportar mantenimiento de activos asignados a su empleado")))
                .thenReturn(empleadoId);
    }

    @GetMapping
    public Mono<ResponseEntity<ActionResponse<List<MantenimientoResponse>>>> listar() {
        return usuarioActual.obtener()
                .flatMapMany(usuario -> usuario.getRol() == Rol.EMPLEADO
                        ? mantenimientos.listarPorEmpleado(UsuarioActualService.empleadoId(usuario))
                        : mantenimientos.listarTodos())
                .map(this::toResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Mantenimientos obtenidos", listado)));
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<ActionResponse<MantenimientoResponse>>> buscar(@PathVariable Long id) {
        return mantenimientos.buscarPorId(id)
                .flatMap(mantenimiento -> usuarioActual.obtener()
                        .filter(usuario -> usuario.getRol() != Rol.EMPLEADO
                                || mantenimiento.getEmpleado().getId().equals(UsuarioActualService.empleadoId(usuario)))
                        .switchIfEmpty(Mono.error(() -> new AccessDeniedException(
                                "Solo puede consultar sus propios reportes de mantenimiento")))
                        .map(usuario -> ResponseEntity.ok(ActionResponse.ok("Mantenimiento encontrado",
                                toResponse(mantenimiento)))));
    }

    @PutMapping("/{id}/estado")
    public Mono<ResponseEntity<ActionResponse<MantenimientoResponse>>> actualizarEstado(
            @PathVariable Long id, @Valid @RequestBody MantenimientoEstadoRequest request) {
        return usuarioActual.obtener()
                .flatMap(usuario -> mantenimientos.actualizarEstado(id, request.getEstado(), usuario.getId()))
                .map(actualizado -> ResponseEntity.ok(ActionResponse.ok("Estado de mantenimiento actualizado",
                        toResponse(actualizado))));
    }

    private MantenimientoResponse toResponse(Mantenimiento mantenimiento) {
        return MantenimientoResponse.builder()
                .id(mantenimiento.getId())
                .activo(DtoMapper.toActivoResponse(mantenimiento.getActivo()))
                .empleado(DtoMapper.toEmpleadoSeleccionResponse(mantenimiento.getEmpleado()))
                .tipo(mantenimiento.getTipo())
                .descripcion(mantenimiento.getDescripcion())
                .estado(mantenimiento.getEstado())
                .fechaReporte(mantenimiento.getFechaReporte())
                .fechaResolucion(mantenimiento.getFechaResolucion())
                .build();
    }
}
