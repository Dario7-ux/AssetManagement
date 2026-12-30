package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.assets.application.ports.in.ConsultarDepreciacionUseCase;
import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.domain.models.Rol;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.DepreciacionResponse;
import org.example.assets.infraestructure.securite.UsuarioActualService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/activos/{id}/depreciacion")
@Tag(name = "Depreciación", description = "Depreciación anual de los activos (programación reactiva)")
@SecurityRequirement(name = "BearerAuth")
public class DepreciacionController {

    private final ConsultarDepreciacionUseCase depreciaciones;
    private final GestionarActivoUseCase activos;
    private final UsuarioActualService usuarioActual;

    public DepreciacionController(ConsultarDepreciacionUseCase depreciaciones, GestionarActivoUseCase activos,
                                  UsuarioActualService usuarioActual) {
        this.depreciaciones = depreciaciones;
        this.activos = activos;
        this.usuarioActual = usuarioActual;
    }

    @GetMapping
    @Operation(summary = "Resumen de depreciación", description = "Valor actual y detalle anual desde la compra hasta hoy (Mono)")
    public Mono<ResponseEntity<ActionResponse<DepreciacionResponse>>> consultar(@PathVariable Long id) {
        validarAcceso(id);
        return depreciaciones.consultar(id)
                .map(DepreciacionResponse::de)
                .map(respuesta -> ResponseEntity.ok(ActionResponse.ok("Depreciación calculada", respuesta)));
    }

    @GetMapping("/anual")
    @Operation(summary = "Historial anual", description = "Un elemento por año desde la compra hasta hoy (Flux)")
    public Flux<DepreciacionResponse.Periodo> historialAnual(@PathVariable Long id) {
        validarAcceso(id);
        return depreciaciones.historialAnual(id).map(DepreciacionResponse.Periodo::de);
    }

    /** Se valida en el hilo de la petición, donde está disponible el usuario autenticado. */
    private void validarAcceso(Long activoId) {
        if (usuarioActual.obtener().getRol() == Rol.EMPLEADO
                && !activos.estaAsignadoAEmpleado(activoId, usuarioActual.empleadoId())) {
            throw new AccessDeniedException("Solo puede consultar activos asignados actualmente a su empleado");
        }
    }
}
