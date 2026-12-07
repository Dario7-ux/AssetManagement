package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.EmpleadoUseCase;
import org.example.assets.domain.models.Empleado;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.EmpleadoRequest;
import org.example.assets.infraestructure.controllers.dtos.EmpleadoResponse;
import org.example.assets.infraestructure.controllers.dtos.EmpleadoSeleccionResponse;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<ActionResponse<EmpleadoResponse>> crear(@Valid @RequestBody EmpleadoRequest request) {
        Empleado guardado = empleados.registrar(toDomain(request));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ActionResponse.ok("Empleado creado", DtoMapper.toEmpleadoResponse(guardado)));
    }

    @GetMapping
    public ResponseEntity<ActionResponse<List<EmpleadoResponse>>> listar() {
        return ResponseEntity.ok(ActionResponse.ok("Empleados obtenidos",
                empleados.listarActivos().stream().map(DtoMapper::toEmpleadoResponse).toList()));
    }

    @GetMapping("/directorio")
    public ResponseEntity<ActionResponse<List<EmpleadoSeleccionResponse>>> directorio() {
        List<EmpleadoSeleccionResponse> listado = empleados.listarActivos().stream()
                .map(DtoMapper::toEmpleadoSeleccionResponse)
                .toList();
        return ResponseEntity.ok(ActionResponse.ok("Directorio de empleados obtenido", listado));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ActionResponse<EmpleadoResponse>> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(ActionResponse.ok("Empleado encontrado",
                DtoMapper.toEmpleadoResponse(empleados.buscarPorId(id))));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ActionResponse<EmpleadoResponse>> actualizar(
            @PathVariable Long id, @Valid @RequestBody EmpleadoRequest request) {
        return ResponseEntity.ok(ActionResponse.ok("Empleado actualizado",
                DtoMapper.toEmpleadoResponse(empleados.actualizar(id, toDomain(request)))));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ActionResponse<Void>> eliminar(@PathVariable Long id) {
        empleados.eliminar(id);
        return ResponseEntity.ok(ActionResponse.ok("Empleado eliminado", null));
    }

    private Empleado toDomain(EmpleadoRequest request) {
        Empleado empleado = new Empleado();
        empleado.setCedula(request.getCedula());
        empleado.setNombres(request.getNombres());
        empleado.setApellidos(request.getApellidos());
        empleado.setCargo(request.getCargo());
        empleado.setDepartamentoId(request.getDepartamentoId());
        empleado.setActivo(request.getActivo() == null || request.getActivo());
        return empleado;
    }
}
