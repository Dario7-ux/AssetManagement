package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DevolucionRequest {

    private LocalDate fechaDevolucion; // Opcional, default fecha actual

    @Size(max = 1000, message = "El texto de observaciones no puede pasar de 1000 caracteres")
    private String observaciones;
}

