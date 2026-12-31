package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class EmpleadoRequest {
    @NotBlank
    private String cedula;
    @NotBlank
    @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
    private String nombres;
    @NotBlank
    @Size(max = 100, message = "El apellido no puede pasar de 100 caracteres")
    private String apellidos;
    @Size(max = 100, message = "El cargo no puede pasar de 100 caracteres")
    private String cargo;
    @NotNull
    private Long departamentoId;
    private Boolean activo; // Opcional: al crear es true y al editar conserva el valor actual
}
