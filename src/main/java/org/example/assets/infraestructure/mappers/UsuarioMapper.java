package org.example.assets.infraestructure.mappers;

import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.Rol;
import org.example.assets.domain.models.Usuario;
import org.example.assets.infraestructure.entities.UsuarioEntity;

import java.util.Locale;

public class UsuarioMapper {

    public static Usuario toDomain(UsuarioEntity entity, Empleado empleado) {
        if (entity == null) {
            return null;
        }
        String valorRol = entity.getRol();
        Rol rol = valorRol == null ? null : switch (valorRol.replaceFirst("^ROLE_", "").toUpperCase(Locale.ROOT)) {
            case "ADMIN" -> Rol.ADMIN;
            case "GESTOR", "MANAGER" -> Rol.GESTOR;
            case "EMPLEADO", "EMPLOYEE", "USER" -> Rol.EMPLEADO;
            default -> throw new IllegalStateException("Rol desconocido almacenado para usuario id " + entity.getId());
        };
        if (rol == null) throw new IllegalStateException("Usuario sin rol en la base de datos: " + entity.getId());
        Usuario usuario = new Usuario(
                entity.getId(),
                entity.getUsername(),
                entity.getPassword(),
                rol,
                Boolean.TRUE.equals(entity.getActivo()),
                entity.getCreado(),
                entity.getModificado()
        );
        usuario.setEmail(entity.getEmail());
        usuario.setEmpleado(empleado);
        return usuario;
    }

    public static UsuarioEntity toEntity(Usuario domain) {
        if (domain == null) {
            return null;
        }
        return UsuarioEntity.builder()
                .id(domain.getId())
                .username(domain.getUsername())
                .email(domain.getEmail())
                .password(domain.getPassword())
                .rol(domain.getRol() != null ? domain.getRol().name() : "EMPLEADO")
                .empleadoId(domain.getEmpleado() != null ? domain.getEmpleado().getId() : null)
                .activo(domain.isActivo())
                .creado(domain.getCreado())
                .modificado(domain.getModificado())
                .build();
    }
}
