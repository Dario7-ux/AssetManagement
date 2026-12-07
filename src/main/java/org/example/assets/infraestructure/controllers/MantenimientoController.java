package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.application.ports.in.MantenimientoUseCase;
import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.domain.models.Rol;
import org.example.assets.infraestructure.controllers.dtos.*;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.example.assets.infraestructure.securite.UsuarioActualService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<ActionResponse<MantenimientoResponse>> reportar(
            @Valid @RequestBody MantenimientoRequest request) {
        var usuario = usuarioActual.obtener();
        Long empleadoId;
        if (usuario.getRol() == Rol.EMPLEADO) {
            empleadoId = usuarioActual.empleadoId();
            if (!activos.estaAsignadoAEmpleado(request.getActivoId(), empleadoId)) {
                throw new AccessDeniedException("Solo puede reportar mantenimiento de activos asignados a su empleado");
            }
        } else {
            empleadoId = request.getEmpleadoId();
        }
        Mantenimiento reportado = mantenimientos.reportar(request.getActivoId(), empleadoId,
                usuario.getId(), request.getTipo(), request.getDescripcion());
        return ResponseEntity.status(HttpStatus.CREATED).body(ActionResponse.ok("Mantenimiento reportado",
                toResponse(reportado)));
    }

    @GetMapping
    public ResponseEntity<ActionResponse<List<MantenimientoResponse>>> listar() {
        var usuario = usuarioActual.obtener();
        List<Mantenimiento> resultado = usuario.getRol() == Rol.EMPLEADO
                ? mantenimientos.listarPorEmpleado(usuarioActual.empleadoId())
                : mantenimientos.listarTodos();
        return ResponseEntity.ok(ActionResponse.ok("Mantenimientos obtenidos",
                resultado.stream().map(this::toResponse).toList()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActionResponse<MantenimientoResponse>> buscar(@PathVariable Long id) {
        Mantenimiento mantenimiento = mantenimientos.buscarPorId(id);
        var usuario = usuarioActual.obtener();
        if (usuario.getRol() == Rol.EMPLEADO
                && !mantenimiento.getEmpleado().getId().equals(usuarioActual.empleadoId())) {
            throw new AccessDeniedException("Solo puede consultar sus propios reportes de mantenimiento");
        }
        return ResponseEntity.ok(ActionResponse.ok("Mantenimiento encontrado", toResponse(mantenimiento)));
    }

    @PutMapping("/{id}/estado")
    public ResponseEntity<ActionResponse<MantenimientoResponse>> actualizarEstado(
            @PathVariable Long id, @Valid @RequestBody MantenimientoEstadoRequest request) {
        Mantenimiento actualizado = mantenimientos.actualizarEstado(
                id, request.getEstado(), usuarioActual.obtener().getId());
        return ResponseEntity.ok(ActionResponse.ok("Estado de mantenimiento actualizado", toResponse(actualizado)));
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
