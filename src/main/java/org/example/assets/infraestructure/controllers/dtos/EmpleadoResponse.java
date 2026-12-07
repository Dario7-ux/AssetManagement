package org.example.assets.infraestructure.controllers.dtos;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class EmpleadoResponse {
    Long id;
    String cedula;
    String nombres;
    String apellidos;
    String cargo;
    boolean activo;
    DepartamentoResponse departamento;
}
