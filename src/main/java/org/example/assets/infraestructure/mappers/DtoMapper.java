package org.example.assets.infraestructure.mappers;

import org.example.assets.domain.models.*;
import org.example.assets.infraestructure.controllers.dtos.*;

public class DtoMapper {

    public static UsuarioResponse toUsuarioResponse(Usuario usuario) {
        if (usuario == null) return null;
        return UsuarioResponse.builder()
                .id(usuario.getId())
                .username(usuario.getUsername())
                .rol(usuario.getRol().name())
                .activo(usuario.isActivo())
                .email(usuario.getEmail())
                .empleadoId(usuario.getEmpleado() != null ? usuario.getEmpleado().getId() : null)
                .creado(usuario.getCreado())
                .build();
    }

    public static CategoriaResponse toCategoriaResponse(Categoria categoria) {
        if (categoria == null) return null;
        return CategoriaResponse.builder()
                .id(categoria.getId())
                .codigo(categoria.getCodigo())
                .nombre(categoria.getNombre())
                .descripcion(categoria.getDescripcion())
                .vidaUtilAnios(categoria.getVidaUtilAnios())
                .tasaDepreciacionAnual(categoria.getTasaDepreciacionAnual())
                .stockMinimo(categoria.getStockMinimo())
                .creado(categoria.getCreado())
                .build();
    }

    public static DepartamentoResponse toDepartamentoResponse(Departamento departamento) {
        if (departamento == null) return null;
        return DepartamentoResponse.builder()
                .id(departamento.getId())
                .codigo(departamento.getCodigo())
                .nombre(departamento.getNombre())
                .edificio(departamento.getEdificio())
                .piso(departamento.getPiso())
                .presupuestoMaximo(departamento.getPresupuestoMaximo())
                .valorActualActivos(departamento.getValorActualActivos())
                .creado(departamento.getCreado())
                .modificado(departamento.getModificado())
                .build();
    }

    public static ActivoResponse toActivoResponse(Activo activo) {
        if (activo == null) return null;
        return ActivoResponse.builder()
                .id(activo.getId())
                .codigoInventario(activo.getCodigoInventario())
                .nombre(activo.getNombre())
                .marca(activo.getMarca())
                .modelo(activo.getModelo())
                .numeroSerie(activo.getNumeroSerie())
                .costoAdquisicion(activo.getCostoAdquisicion())
                .moneda(activo.getMoneda())
                .estado(activo.getEstado())
                .fechaAdquisicion(activo.getFechaAdquisicion())
                .finGarantia(activo.getFinGarantia())
                .categoria(toCategoriaResponse(activo.getCategoria()))
                .creado(activo.getCreado())
                .build();
    }

    public static EmpleadoResponse toEmpleadoResponse(Empleado empleado) {
        if (empleado == null) return null;
        return EmpleadoResponse.builder()
                .id(empleado.getId())
                .cedula(empleado.getCedula())
                .nombres(empleado.getNombres())
                .apellidos(empleado.getApellidos())
                .cargo(empleado.getCargo())
                .activo(empleado.isActivo())
                .departamento(toDepartamentoResponse(empleado.getDepartamento()))
                .build();
    }

    public static EmpleadoSeleccionResponse toEmpleadoSeleccionResponse(Empleado empleado) {
        if (empleado == null) return null;
        return EmpleadoSeleccionResponse.builder()
                .id(empleado.getId())
                .nombres(empleado.getNombres())
                .apellidos(empleado.getApellidos())
                .departamentoId(empleado.getDepartamentoId())
                .departamento(empleado.getDepartamento() == null
                        ? null : empleado.getDepartamento().getNombre())
                .build();
    }

    public static UsuarioBasicoResponse toUsuarioBasicoResponse(Usuario usuario) {
        if (usuario == null) return null;
        return UsuarioBasicoResponse.builder()
                .id(usuario.getId())
                .username(usuario.getUsername())
                .rol(usuario.getRol().name())
                .build();
    }

    public static AsignacionResponse toAsignacionResponse(Asignacion asignacion) {
        if (asignacion == null) return null;
        return AsignacionResponse.builder()
                .id(asignacion.getId())
                .activo(toActivoResponse(asignacion.getActivo()))
                .empleado(toEmpleadoSeleccionResponse(asignacion.getEmpleado()))
                .gestor(toUsuarioBasicoResponse(asignacion.getGestor()))
                .fechaAsignacion(asignacion.getFechaAsignacion())
                .fechaDevolucion(asignacion.getFechaDevolucion())
                .esPrestamo(asignacion.isPrestamo())
                .fechaLimiteDevolucion(asignacion.getFechaLimiteDevolucion())
                .estadoAsignacion(asignacion.getEstadoAsignacion())
                .observaciones(asignacion.getObservaciones())
                .creado(asignacion.getCreado())
                .build();
    }
}
