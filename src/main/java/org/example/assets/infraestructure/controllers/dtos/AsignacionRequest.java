package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AsignacionRequest {

    @NotNull(message = "El id del activo es obligatorio")
    private Long activoId;

    @NotNull(message = "El id del empleado custodio es obligatorio")
    private Long empleadoId;

    private LocalDate fechaAsignacion; // Opcional, default fecha actual

    private Boolean esPrestamo = false;

    private LocalDate fechaLimiteDevolucion;

    @Size(max = 1000, message = "El texto de observaciones no puede pasar de 1000 caracteres")
    private String observaciones;
}
