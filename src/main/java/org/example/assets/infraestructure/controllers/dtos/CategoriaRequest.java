package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoriaRequest {

    @NotBlank(message = "El codigo es obligatorio")
    @Size(max = 20, message = "El código no puede pasar de 20 caracteres")
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
    private String nombre;

    @Size(max = 255, message = "La descripción no puede pasar de 255 caracteres")
    private String descripcion;

    @Min(value = 1, message = "La vida util debe ser de al menos 1 anio")
    private Integer vidaUtilAnios;

    @DecimalMin(value = "0.01", message = "La tasa de depreciacion debe ser mayor a 0")
    private BigDecimal tasaDepreciacionAnual;

    @Min(value = 0, message = "El stock minimo no puede ser negativo")
    private Integer stockMinimo;
}
