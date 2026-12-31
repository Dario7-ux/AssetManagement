package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.ActivoConReporteAbiertoException;
import org.example.assets.domain.exception.reglas.ActivoDadoDeBajaException;
import org.example.assets.domain.exception.reglas.CambioEstadoInvalidoException;
import org.example.assets.domain.exception.reglas.MantenimientoResueltoException;
import org.example.assets.domain.exception.reglas.ReportanteInactivoException;
import org.example.assets.domain.exception.reglas.ReportanteNoAutorizadoException;

import java.time.LocalDateTime;

public class Mantenimiento {
    private Long id;
    private Activo activo;
    private Empleado empleado;
    private Usuario usuario;
    private TipoMantenimiento tipo;
    private String descripcion;
    private EstadoMantenimiento estado;
    private LocalDateTime fechaReporte;
    private LocalDateTime fechaResolucion;

    public Mantenimiento() {
    }

    public static Mantenimiento reportar(Activo activo, Empleado empleado, TipoMantenimiento tipo, String descripcion) {
        if (activo == null || empleado == null) {
            throw new DatoInvalidoException("El activo y el empleado son obligatorios");
        }
        // Regla 1: solo un empleado activo puede reportar.
        if (!empleado.isActivo()) {
            throw new ReportanteInactivoException("Solo un empleado activo puede reportar un mantenimiento");
        }
        // Regla 2: no se reporta mantenimiento de un activo dado de baja.
        if (activo.getEstado() == EstadoActivo.DE_BAJA) {
            throw new ActivoDadoDeBajaException("No se puede reportar mantenimiento para un activo dado de baja");
        }
        if (tipo == null || descripcion == null || descripcion.isBlank()) {
            throw new DatoInvalidoException("El tipo y la descripción del mantenimiento son obligatorios");
        }
        Mantenimiento mantenimiento = new Mantenimiento();
        mantenimiento.activo = activo;
        mantenimiento.empleado = empleado;
        mantenimiento.tipo = tipo;
        mantenimiento.descripcion = descripcion.trim();
        mantenimiento.estado = EstadoMantenimiento.ABIERTO;
        mantenimiento.fechaReporte = LocalDateTime.now();
        return mantenimiento;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Activo getActivo() { return activo; }
    public void setActivo(Activo activo) { this.activo = activo; }
    public Empleado getEmpleado() { return empleado; }
    public void setEmpleado(Empleado empleado) { this.empleado = empleado; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public TipoMantenimiento getTipo() { return tipo; }
    public void setTipo(TipoMantenimiento tipo) { this.tipo = tipo; }
    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }
    public EstadoMantenimiento getEstado() { return estado; }
    public void setEstado(EstadoMantenimiento estado) { this.estado = estado; }
    public LocalDateTime getFechaReporte() { return fechaReporte; }
    public void setFechaReporte(LocalDateTime fechaReporte) { this.fechaReporte = fechaReporte; }
    public LocalDateTime getFechaResolucion() { return fechaResolucion; }
    public void setFechaResolucion(LocalDateTime fechaResolucion) { this.fechaResolucion = fechaResolucion; }

    // ===================== Reglas de negocio =====================

    /**
     * Regla 3: flujo de estados ABIERTO -> EN_PROCESO -> RESUELTO.
     * Un mantenimiento resuelto no se reabre y no se pueden saltar estados.
     */
    public void cambiarEstado(EstadoMantenimiento nuevoEstado, Usuario responsable) {
        if (nuevoEstado == null) throw new DatoInvalidoException("El nuevo estado es obligatorio");
        if (this.estado == EstadoMantenimiento.RESUELTO) {
            throw new MantenimientoResueltoException("Un mantenimiento resuelto no puede reabrirse");
        }
        if (this.estado == EstadoMantenimiento.ABIERTO && nuevoEstado != EstadoMantenimiento.EN_PROCESO) {
            throw new CambioEstadoInvalidoException("Un mantenimiento abierto primero debe pasar a En proceso");
        }
        if (this.estado == EstadoMantenimiento.EN_PROCESO && nuevoEstado != EstadoMantenimiento.RESUELTO) {
            throw new CambioEstadoInvalidoException("Un mantenimiento en proceso solo puede pasar a Resuelto");
        }
        this.usuario = responsable;
        this.estado = nuevoEstado;
        if (nuevoEstado == EstadoMantenimiento.RESUELTO) this.fechaResolucion = LocalDateTime.now();
    }

    /** Regla 4: solo el empleado que tiene el activo asignado puede reportarlo. */
    public static void validarReportante(Long empleadoReportanteId, Long empleadoCustodioId) {
        if (empleadoCustodioId != null && !empleadoCustodioId.equals(empleadoReportanteId)) {
            throw new ReportanteNoAutorizadoException("Solo el empleado que tiene asignado el activo puede reportar su mantenimiento");
        }
    }

    /** Regla 5: un activo solo puede tener un reporte sin resolver a la vez. */
    public static void validarSinReporteAbierto(boolean tieneReporteSinResolver) {
        if (tieneReporteSinResolver) {
            throw new ActivoConReporteAbiertoException("Este activo ya tiene un reporte sin resolver");
        }
    }
}
