package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;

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
        if (activo == null || empleado == null || !empleado.isActivo()) {
            throw new DatoInvalidoException("El activo y el empleado activo son obligatorios");
        }
        if (tipo == null || descripcion == null || descripcion.isBlank()) {
            throw new DatoInvalidoException("El tipo y la descripcion del mantenimiento son obligatorios");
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
}
