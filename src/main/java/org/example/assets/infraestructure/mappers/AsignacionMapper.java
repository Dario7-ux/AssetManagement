package org.example.assets.infraestructure.mappers;

import org.example.assets.domain.models.Asignacion;
import org.example.assets.infraestructure.entities.AsignacionEntity;

public class AsignacionMapper {

    public static Asignacion toDomain(AsignacionEntity entity) {
        if (entity == null) {
            return null;
        }
        return new Asignacion(
                entity.getId(),
                ActivoMapper.toDomain(entity.getActivo()),
                EmpleadoMapper.toDomain(entity.getEmpleado()),
                UsuarioMapper.toDomain(entity.getGestor()),
                entity.getFechaAsignacion(),
                entity.getFechaDevolucion(),
                Boolean.TRUE.equals(entity.getEsPrestamo()),
                entity.getFechaLimiteDevolucion(),
                entity.getEstadoAsignacion(),
                entity.getObservaciones(),
                entity.getCreado(),
                entity.getModificado()
        );
    }

    public static AsignacionEntity toEntity(Asignacion domain) {
        if (domain == null) {
            return null;
        }
        return AsignacionEntity.builder()
                .id(domain.getId())
                .activo(ActivoMapper.toEntity(domain.getActivo()))
                .empleado(EmpleadoMapper.toEntity(domain.getEmpleado()))
                .gestor(UsuarioMapper.toEntity(domain.getGestor()))
                .fechaAsignacion(domain.getFechaAsignacion())
                .fechaDevolucion(domain.getFechaDevolucion())
                .esPrestamo(domain.isPrestamo())
                .fechaLimiteDevolucion(domain.getFechaLimiteDevolucion())
                .estadoAsignacion(domain.getEstadoAsignacion())
                .observaciones(domain.getObservaciones())
                .creado(domain.getCreado())
                .modificado(domain.getModificado())
                .build();
    }
}
