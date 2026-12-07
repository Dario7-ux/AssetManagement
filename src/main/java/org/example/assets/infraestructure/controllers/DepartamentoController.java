package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.example.assets.application.ports.in.DepartamentoUseCase;
import org.example.assets.domain.models.Departamento;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.DepartamentoRequest;
import org.example.assets.infraestructure.controllers.dtos.DepartamentoResponse;
import org.example.assets.infraestructure.mappers.DtoMapper;
import org.example.assets.infraestructure.securite.UsuarioActualService;
import org.example.assets.domain.models.Rol;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/departamentos")
@Tag(name = "Departamentos", description = "Gestion de areas organizacionales")
@SecurityRequirement(name = "BearerAuth")
public class DepartamentoController {

    private final DepartamentoUseCase departamentoUseCase;
    private final UsuarioActualService usuarioActual;

    public DepartamentoController(DepartamentoUseCase departamentoUseCase, UsuarioActualService usuarioActual) {
        this.departamentoUseCase = departamentoUseCase;
        this.usuarioActual = usuarioActual;
    }

    @PostMapping
    @Operation(summary = "Registrar nuevo departamento", description = "Crea un area organizacional (Requiere ADMIN)")
    public ResponseEntity<ActionResponse<DepartamentoResponse>> registrar(@Valid @RequestBody DepartamentoRequest request) {
        Departamento nuevo = Departamento.nuevo(
                request.getCodigo(),
                request.getNombre(),
                request.getEdificio(),
                request.getPiso(),
                request.getPresupuestoMaximo()
        );
        Departamento guardado = departamentoUseCase.registrar(nuevo);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ActionResponse.ok("Departamento registrado exitosamente", DtoMapper.toDepartamentoResponse(guardado)));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar departamento", description = "Actualiza datos de departamento sin modificar el valor acumulado de activos")
    public ResponseEntity<ActionResponse<DepartamentoResponse>> actualizar(
            @PathVariable Long id, @Valid @RequestBody DepartamentoRequest request) {
        Departamento cambios = new Departamento();
        cambios.setCodigo(request.getCodigo());
        cambios.setNombre(request.getNombre());
        cambios.setEdificio(request.getEdificio());
        cambios.setPiso(request.getPiso());
        cambios.setPresupuestoMaximo(request.getPresupuestoMaximo());
        Departamento actualizado = departamentoUseCase.actualizar(id, cambios);
        return ResponseEntity.ok(ActionResponse.ok("Departamento actualizado exitosamente", DtoMapper.toDepartamentoResponse(actualizado)));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Eliminar departamento", description = "Elimina un departamento sin activos asociados")
    public ResponseEntity<ActionResponse<Void>> eliminar(@PathVariable Long id) {
        departamentoUseCase.eliminar(id);
        return ResponseEntity.ok(ActionResponse.ok("Departamento eliminado exitosamente", null));
    }

    @GetMapping
    @Operation(summary = "Listar departamentos", description = "EMPLEADO solo recibe su propio departamento")
    public ResponseEntity<ActionResponse<List<DepartamentoResponse>>> listarTodos() {
        List<Departamento> departamentos = departamentoUseCase.listarTodos();
        if (usuarioActual.obtener().getRol() == Rol.EMPLEADO) {
            Long propio = usuarioActual.departamentoId();
            departamentos = departamentos.stream().filter(d -> propio.equals(d.getId())).toList();
        }
        List<DepartamentoResponse> listado = departamentos.stream()
                .map(DtoMapper::toDepartamentoResponse)
                .toList();
        return ResponseEntity.ok(ActionResponse.ok("Departamentos obtenidos exitosamente", listado));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar departamento por ID", description = "Obtiene los datos de un departamento")
    public ResponseEntity<ActionResponse<DepartamentoResponse>> buscarPorId(@PathVariable Long id) {
        Departamento depto = departamentoUseCase.buscarPorId(id);
        if (usuarioActual.obtener().getRol() == Rol.EMPLEADO && !id.equals(usuarioActual.departamentoId())) {
            throw new AccessDeniedException("Solo puede consultar su propio departamento");
        }
        return ResponseEntity.ok(ActionResponse.ok("Departamento encontrado", DtoMapper.toDepartamentoResponse(depto)));
    }
}
