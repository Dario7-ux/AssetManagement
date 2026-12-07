package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EmpleadoRequest {
    @NotBlank
    private String cedula;
    @NotBlank
    private String nombres;
    @NotBlank
    private String apellidos;
    private String cargo;
    @NotNull
    private Long departamentoId;
    private Boolean activo = true;
}
