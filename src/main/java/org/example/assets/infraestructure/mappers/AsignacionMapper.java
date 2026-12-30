package org.example.assets.infraestructure.mappers;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Asignacion;
import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.entities.AsignacionEntity;

public class AsignacionMapper {

    public static Asignacion toDomain(AsignacionEntity entity, Activo activo, Empleado empleado, Usuario gestor) {
        if (entity == null) {
            return null;
        }
        return new Asignacion(
                entity.getId(),
                activo,
                empleado,
                gestor,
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
                .activoId(domain.getActivo().getId())
                .empleadoId(domain.getEmpleado().getId())
                .gestorId(domain.getGestor().getId())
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
