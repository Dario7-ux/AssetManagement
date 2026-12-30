package org.example.assets.infraestructure.mappers;

import org.example.assets.domain.models.Departamento;
import org.example.assets.domain.models.Empleado;
import org.example.assets.infraestructure.controllers.dtos.EmpleadoRequest;
import org.example.assets.infraestructure.entities.EmpleadoEntity;

public final class EmpleadoMapper {
    private EmpleadoMapper() {
    }

    public static Empleado toDomain(EmpleadoRequest request) {
        if (request == null) return null;
        Empleado empleado = new Empleado();
        empleado.setCedula(request.getCedula());
        empleado.setNombres(request.getNombres());
        empleado.setApellidos(request.getApellidos());
        empleado.setCargo(request.getCargo());
        empleado.setDepartamentoId(request.getDepartamentoId());
        empleado.setActivo(request.getActivo() == null || request.getActivo());
        return empleado;
    }

    public static Empleado toDomain(EmpleadoEntity entity, Departamento departamento) {
        if (entity == null) return null;
        Empleado empleado = new Empleado(
                entity.getId(),
                entity.getDepartamentoId(),
                entity.getCedula(),
                entity.getNombres(),
                entity.getApellidos(),
                entity.getCargo(),
                Boolean.TRUE.equals(entity.getActivo()),
                departamento);
        return empleado;
    }

    public static EmpleadoEntity toEntity(Empleado domain) {
        if (domain == null) return null;
        EmpleadoEntity entity = new EmpleadoEntity();
        entity.setId(domain.getId());
        entity.setCedula(domain.getCedula());
        entity.setNombres(domain.getNombres());
        entity.setApellidos(domain.getApellidos());
        entity.setCargo(domain.getCargo());
        entity.setActivo(domain.isActivo());
        entity.setDepartamentoId(domain.getDepartamentoId());
        return entity;
    }
}
