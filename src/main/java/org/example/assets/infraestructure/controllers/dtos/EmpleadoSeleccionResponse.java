package org.example.assets.infraestructure.controllers.dtos;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class EmpleadoSeleccionResponse {
    Long id;
    String nombres;
    String apellidos;
    Long departamentoId;
    String departamento;
}
