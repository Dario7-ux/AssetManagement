package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActivoRequest {

    @NotBlank(message = "El codigo de inventario es obligatorio")
    @Size(max = 50, message = "El código no puede pasar de 50 caracteres")
    private String codigoInventario;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 150, message = "El nombre no puede pasar de 150 caracteres")
    private String nombre;

    @Size(max = 100, message = "La marca no puede pasar de 100 caracteres")
    private String marca;
    @Size(max = 100, message = "El modelo no puede pasar de 100 caracteres")
    private String modelo;

    @NotBlank(message = "El numero de serie es obligatorio")
    @Size(max = 100, message = "El número de serie no puede pasar de 100 caracteres")
    private String numeroSerie;

    @NotNull(message = "El costo de adquisicion es obligatorio")
    @DecimalMin(value = "0.01", message = "El costo de adquisicion debe ser mayor a 0")
    @DecimalMax(value = "999999999999.99", message = "El costo es demasiado grande")
    private BigDecimal costoAdquisicion;

    @Size(max = 10, message = "La moneda no puede pasar de 10 caracteres")
    private String moneda; // Opcional, default USD

    @NotNull(message = "La fecha de adquisicion es obligatoria")
    private LocalDate fechaAdquisicion;

    private LocalDate finGarantia;

    @NotNull(message = "El id de la categoria es obligatorio")
    private Long categoriaId;

}
