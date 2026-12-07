package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.example.assets.domain.models.EstadoMantenimiento;

@Data
public class MantenimientoEstadoRequest {
    @NotNull
    private EstadoMantenimiento estado;
}
