package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.example.assets.domain.models.TipoMantenimiento;

@Data
public class MantenimientoRequest {
    @NotNull
    private Long activoId;
    private Long empleadoId;
    @NotNull
    private TipoMantenimiento tipo;
    @NotBlank
    @Size(max = 1000, message = "La descripción no puede pasar de 1000 caracteres")
    private String descripcion;
}
