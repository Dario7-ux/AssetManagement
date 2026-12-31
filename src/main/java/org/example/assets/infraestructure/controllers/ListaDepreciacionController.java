package org.example.assets.infraestructure.controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.example.assets.application.ports.in.ConsultarDepreciacionUseCase;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.example.assets.infraestructure.controllers.dtos.DepreciacionActivoResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.List;

@RestController
@RequestMapping("/api/v1/depreciaciones")
@Tag(name = "Depreciación", description = "Depreciación anual de los activos (programación reactiva)")
@SecurityRequirement(name = "BearerAuth")
public class ListaDepreciacionController {
    private final ConsultarDepreciacionUseCase depreciaciones;

    public ListaDepreciacionController(ConsultarDepreciacionUseCase depreciaciones) {
        this.depreciaciones = depreciaciones;
    }

    @GetMapping
    @Operation(summary = "Depreciación de todos los activos", description = "Incluye los activos que no están de baja (ADMIN o GESTOR)")
    public Mono<ResponseEntity<ActionResponse<List<DepreciacionActivoResponse>>>> listar() {
        return depreciaciones.listar()
                .map(DepreciacionActivoResponse::de)
                .collectList()
                .map(lista -> ResponseEntity.ok(ActionResponse.ok("Depreciación de los activos calculada", lista)));
    }
}
