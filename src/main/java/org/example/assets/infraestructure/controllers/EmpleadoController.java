package org.example.assets.infraestructure.controllers;

import org.example.assets.domain.models.Empleado;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.EmpleadoUseCase;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.EmpleadoRequest;
import org.example.assets.infraestructure.controllers.dtos.EmpleadoResponse;
import org.example.assets.infraestructure.controllers.dtos.EmpleadoSeleccionResponse;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.example.assets.infraestructure.mappers.EmpleadoMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/v1/empleados")
@SecurityRequirement(name = "BearerAuth")
public class EmpleadoController {
    private final EmpleadoUseCase empleados;

    public EmpleadoController(EmpleadoUseCase empleados) {
        this.empleados = empleados;
    }

    @PostMapping
    public Mono<ResponseEntity<ActionResponse<EmpleadoResponse>>> crear(@Valid @RequestBody EmpleadoRequest request) {
        return empleados.registrar(EmpleadoMapper.toDomain(request))
                .map(guardado -> ResponseEntity.status(HttpStatus.CREATED)
                        .body(ActionResponse.ok("Empleado creado", DtoMapper.toEmpleadoResponse(guardado))));
    }

    @GetMapping
    public Mono<ResponseEntity<ActionResponse<List<EmpleadoResponse>>>> listar(
            @RequestParam(defaultValue = "false") boolean incluirInactivos) {
        return (incluirInactivos ? empleados.listarTodos() : empleados.listarActivos())
                .map(DtoMapper::toEmpleadoResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Empleados obtenidos", listado)));
    }

    @GetMapping("/directorio")
    public Mono<ResponseEntity<ActionResponse<List<EmpleadoSeleccionResponse>>>> directorio() {
        return empleados.listarActivos()
                .map(DtoMapper::toEmpleadoSeleccionResponse)
                .collectList()
                .map(listado -> ResponseEntity.ok(ActionResponse.ok("Directorio de empleados obtenido", listado)));
    }

    @GetMapping("/{id}")
    public Mono<ResponseEntity<ActionResponse<EmpleadoResponse>>> buscar(@PathVariable Long id) {
        return empleados.buscarPorId(id)
                .map(empleado -> ResponseEntity.ok(ActionResponse.ok("Empleado encontrado",
                        DtoMapper.toEmpleadoResponse(empleado))));
    }

    @PutMapping("/{id}")
    public Mono<ResponseEntity<ActionResponse<EmpleadoResponse>>> actualizar(
            @PathVariable Long id, @Valid @RequestBody EmpleadoRequest request) {
        // Si no se envía "activo" se conserva el valor actual.
        Mono<Boolean> activo = request.getActivo() != null
                ? Mono.just(request.getActivo())
                : empleados.buscarPorId(id).map(Empleado::isActivo);
        return activo
                .flatMap(valor -> {
                    Empleado cambios = EmpleadoMapper.toDomain(request);
                    cambios.setActivo(valor);
                    return empleados.actualizar(id, cambios);
                })
                .map(actualizado -> ResponseEntity.ok(ActionResponse.ok("Empleado actualizado",
                        DtoMapper.toEmpleadoResponse(actualizado))));
    }

    @DeleteMapping("/{id}")
    public Mono<ResponseEntity<ActionResponse<Void>>> eliminar(@PathVariable Long id) {
        return empleados.eliminar(id)
                .then(Mono.fromSupplier(() -> ResponseEntity.ok(ActionResponse.ok("Empleado eliminado", null))));
    }
}
