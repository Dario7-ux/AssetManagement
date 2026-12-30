package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.AsignarActivoUseCase;
import org.example.assets.domain.models.Rol;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.AsignacionRequest;
import org.example.assets.infraestructure.controllers.dtos.AsignacionResponse;
import org.example.assets.infraestructure.controllers.dtos.DevolucionRequest;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.example.assets.infraestructure.securite.UsuarioActualService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/v1/asignaciones")
@Tag(name = "Asignaciones y Custodia", description = "Control de prestamos, entrega y devolucion de activos a usuarios custodios")
@SecurityRequirement(name = "BearerAuth")
public class AsignacionController {

    private final AsignarActivoUseCase asignarActivoUseCase;
    private final UsuarioActualService usuarioActual;

    public AsignacionController(AsignarActivoUseCase asignarActivoUseCase, UsuarioActualService usuarioActual) {
        this.asignarActivoUseCase = asignarActivoUseCase;
        this.usuarioActual = usuarioActual;
    }

    @PostMapping
    @Operation(summary = "Asignar activo a empleado", description = "Asigna un activo disponible; gestor_id se toma de la sesion autenticada")
    public Mono<ResponseEntity<ActionResponse<AsignacionResponse>>> asignar(@Valid @RequestBody AsignacionRequest request) {
        return usuarioActual.obtener()
                .flatMap(gestor -> asignarActivoUseCase.asignar(
                        request.getActivoId(),
                        request.getEmpleadoId(),
                        gestor.getId(),
                        request.getFechaAsignacion(),
                        Boolean.TRUE.equals(request.getEsPrestamo()),
                        request.getFechaLimiteDevolucion(),
                        request.getObservaciones()))
                .map(asignacion -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ActionResponse.ok("Activo asignado exitosamente al custodio",
                                DtoMapper.toAsignacionResponse(asignacion))));
    }

    @PutMapping("/{id}/devolver")
    @Operation(summary = "Registrar devolucion de activo", description = "Finaliza la asignacion y conserva el historial")
    public Mono<ResponseEntity<ActionResponse<AsignacionResponse>>> devolver(
            @PathVariable Long id,
            @RequestBody(required = false) DevolucionRequest request) {

        DevolucionRequest req = (request != null) ? request : new DevolucionRequest();
        return asignarActivoUseCase.devolver(id, req.getFechaDevolucion(), req.getObservaciones())
                .map(devuelta -> ResponseEntity.ok(ActionResponse.ok("Devolucion procesada exitosamente. Activo disponible nuevamente", DtoMapper.toAsignacionResponse(devuelta))));
    }

    @GetMapping
    @Operation(summary = "Listar todas las asignaciones", description = "Retorna el historial completo de asignaciones y prestamos")
    public Mono<ResponseEntity<ActionResponse<List<AsignacionResponse>>>> listarTodas() {
        return asignarActivoUseCase.listarTodas()
                .map(DtoMapper::toAsignacionResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Historial de asignaciones obtenido", listado)));
    }

    @GetMapping("/activo/{activoId}")
    @Operation(summary = "Historial de asignaciones por activo", description = "Obtiene todas las asignaciones historicas de un activo")
    public Mono<ResponseEntity<ActionResponse<List<AsignacionResponse>>>> listarPorActivo(@PathVariable Long activoId) {
        return asignarActivoUseCase.listarPorActivo(activoId)
                .map(DtoMapper::toAsignacionResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Asignaciones del activo obtenidas", listado)));
    }

    @GetMapping("/empleado/{empleadoId}")
    @Operation(summary = "Historial de asignaciones por empleado", description = "EMPLEADO solo consulta su propio historial")
    public Mono<ResponseEntity<ActionResponse<List<AsignacionResponse>>>> listarPorEmpleado(@PathVariable Long empleadoId) {
        return usuarioActual.obtener()
                .filter(usuario -> usuario.getRol() != Rol.EMPLEADO
                        || UsuarioActualService.empleadoId(usuario).equals(empleadoId))
                .switchIfEmpty(Mono.error(() ->
                        new AccessDeniedException("Solo puede consultar sus propias asignaciones")))
                .flatMapMany(usuario -> asignarActivoUseCase.listarPorEmpleado(empleadoId))
                .map(DtoMapper::toAsignacionResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Asignaciones del empleado obtenidas", listado)));
    }

    @GetMapping("/mis")
    @Operation(summary = "Consultar mi historial de asignaciones")
    public Mono<ResponseEntity<ActionResponse<List<AsignacionResponse>>>> listarMias() {
        return usuarioActual.obtener()
                .filter(usuario -> usuario.getRol() == Rol.EMPLEADO)
                .switchIfEmpty(Mono.error(() ->
                        new AccessDeniedException("Esta consulta es exclusiva para empleados")))
                .flatMapMany(usuario -> asignarActivoUseCase.listarPorEmpleado(UsuarioActualService.empleadoId(usuario)))
                .map(DtoMapper::toAsignacionResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Historial propio obtenido", listado)));
    }
}
