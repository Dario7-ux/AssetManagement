package org.example.assets.infraestructure.mappers;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.entities.MantenimientoEntity;

public final class MantenimientoMapper {
    private MantenimientoMapper() {
    }

    public static Mantenimiento toDomain(MantenimientoEntity entity, Activo activo, Empleado empleado,
                                         Usuario usuario) {
        if (entity == null) return null;
        Mantenimiento model = new Mantenimiento();
        model.setId(entity.getId());
        model.setActivo(activo);
        model.setEmpleado(empleado);
        model.setUsuario(usuario);
        model.setTipo(entity.getTipo());
        model.setDescripcion(entity.getDescripcion());
        model.setEstado(entity.getEstado());
        model.setFechaReporte(entity.getFechaReporte());
        model.setFechaResolucion(entity.getFechaResolucion());
        return model;
    }

    public static MantenimientoEntity toEntity(Mantenimiento model) {
        if (model == null) return null;
        return MantenimientoEntity.builder()
                .id(model.getId())
                .activoId(model.getActivo().getId())
                .empleadoId(model.getEmpleado().getId())
                .usuarioId(model.getUsuario() != null ? model.getUsuario().getId() : null)
                .tipo(model.getTipo())
                .descripcion(model.getDescripcion())
                .estado(model.getEstado())
                .fechaReporte(model.getFechaReporte())
                .fechaResolucion(model.getFechaResolucion())
                .build();
    }
}
