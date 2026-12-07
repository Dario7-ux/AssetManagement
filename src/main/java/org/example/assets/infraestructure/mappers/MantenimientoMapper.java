package org.example.assets.infraestructure.mappers;

import org.example.assets.domain.models.Mantenimiento;
import org.example.assets.infraestructure.entities.MantenimientoEntity;

public final class MantenimientoMapper {
    private MantenimientoMapper() {
    }

    public static Mantenimiento toDomain(MantenimientoEntity entity) {
        if (entity == null) return null;
        Mantenimiento model = new Mantenimiento();
        model.setId(entity.getId());
        model.setActivo(ActivoMapper.toDomain(entity.getActivo()));
        model.setEmpleado(EmpleadoMapper.toDomain(entity.getEmpleado()));
        model.setUsuario(UsuarioMapper.toDomain(entity.getUsuario()));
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
                .activo(ActivoMapper.toEntity(model.getActivo()))
                .empleado(EmpleadoMapper.toEntity(model.getEmpleado()))
                .usuario(UsuarioMapper.toEntity(model.getUsuario()))
                .tipo(model.getTipo())
                .descripcion(model.getDescripcion())
                .estado(model.getEstado())
                .fechaReporte(model.getFechaReporte())
                .fechaResolucion(model.getFechaResolucion())
                .build();
    }
}
