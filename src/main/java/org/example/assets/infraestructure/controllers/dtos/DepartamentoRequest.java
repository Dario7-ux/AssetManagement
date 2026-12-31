package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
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
public class DepartamentoRequest {

    @NotBlank(message = "El codigo es obligatorio")
    @Size(max = 20, message = "El código no puede pasar de 20 caracteres")
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
    private String nombre;

    @Size(max = 100, message = "El edificio no puede pasar de 100 caracteres")
    private String edificio;
    @Size(max = 50, message = "El piso no puede pasar de 50 caracteres")
    private String piso;

    @DecimalMin(value = "0.01", message = "El presupuesto maximo debe ser mayor que cero")
    @DecimalMax(value = "999999999999.99", message = "El presupuesto es demasiado grande")
    private BigDecimal presupuestoMaximo;

}
