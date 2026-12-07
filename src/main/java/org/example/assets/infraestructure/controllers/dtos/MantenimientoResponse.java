package org.example.assets.infraestructure.controllers.dtos;

import lombok.Builder;
import lombok.Value;
import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.domain.models.TipoMantenimiento;

import java.time.LocalDateTime;

@Value
@Builder
public class MantenimientoResponse {
    Long id;
    ActivoResponse activo;
    EmpleadoSeleccionResponse empleado;
    TipoMantenimiento tipo;
    String descripcion;
    EstadoMantenimiento estado;
    LocalDateTime fechaReporte;
    LocalDateTime fechaResolucion;
}
