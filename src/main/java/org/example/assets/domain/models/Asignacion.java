package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.ReglaNegocioException;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Asignacion {

    private Long id;
    private Activo activo;
    private Empleado empleado;
    private Usuario gestor;
    private LocalDate fechaAsignacion;
    private LocalDate fechaDevolucion;
    private boolean prestamo;
    private LocalDate fechaLimiteDevolucion;
    private EstadoAsignacion estadoAsignacion;
    private String observaciones;
    private LocalDateTime creado;
    private LocalDateTime modificado;

    public Asignacion() {
    }

    public Asignacion(Long id, Activo activo, Empleado empleado, Usuario gestor, LocalDate fechaAsignacion,
                      LocalDate fechaDevolucion, boolean prestamo, LocalDate fechaLimiteDevolucion,
                      EstadoAsignacion estadoAsignacion,
                      String observaciones, LocalDateTime creado, LocalDateTime modificado) {
        this.id = id;
        this.activo = activo;
        this.empleado = empleado;
        this.gestor = gestor;
        this.fechaAsignacion = fechaAsignacion;
        this.fechaDevolucion = fechaDevolucion;
        this.prestamo = prestamo;
        this.fechaLimiteDevolucion = fechaLimiteDevolucion;
        this.estadoAsignacion = estadoAsignacion != null ? estadoAsignacion : EstadoAsignacion.ACTIVA;
        this.observaciones = observaciones;
        this.creado = creado;
        this.modificado = modificado;
    }

    public static Asignacion nueva(Activo activo, Empleado empleado, Usuario gestor,
                                   LocalDate fechaAsignacion, boolean prestamo,
                                   LocalDate fechaLimiteDevolucion, String observaciones) {
        if (activo == null) {
            throw new DatoInvalidoException("El activo a asignar es obligatorio");
        }
        if (empleado == null || !empleado.isActivo()) {
            throw new DatoInvalidoException("El empleado custodio debe existir y estar activo");
        }
        if (gestor == null || !gestor.isActivo()) {
            throw new DatoInvalidoException("El gestor autenticado debe estar activo");
        }
        if (prestamo && fechaLimiteDevolucion == null) {
            throw new DatoInvalidoException("La fecha limite es obligatoria para prestamos");
        }
        if (!prestamo && fechaLimiteDevolucion != null) {
            throw new DatoInvalidoException("Solo los prestamos tienen fecha limite");
        }
        if (fechaLimiteDevolucion != null && fechaAsignacion != null
                && fechaLimiteDevolucion.isBefore(fechaAsignacion)) {
            throw new DatoInvalidoException("La fecha limite no puede ser anterior a la asignacion");
        }

        // Valida que el activo este disponible y lo marca como asignado
        activo.marcarComoAsignado();

        LocalDateTime ahora = LocalDateTime.now();
        LocalDate fecha = (fechaAsignacion != null) ? fechaAsignacion : LocalDate.now();

        return new Asignacion(
                null,
                activo,
                empleado,
                gestor,
                fecha,
                null,
                prestamo,
                fechaLimiteDevolucion,
                EstadoAsignacion.ACTIVA,
                observaciones,
                ahora,
                ahora
        );
    }

    /**
     * Regla de Negocio: Finaliza la asignacion, devuelve el activo y lo deja en estado DISPONIBLE.
     */
    public void registrarDevolucion(LocalDate fechaDevolucion, String observacionesDevolucion,
                                    boolean mantenimientoPendiente) {
        if (this.estadoAsignacion == EstadoAsignacion.DEVUELTO) {
            throw new ReglaNegocioException("Esta asignacion ya fue finalizada anteriormente");
        }
        this.fechaDevolucion = (fechaDevolucion != null) ? fechaDevolucion : LocalDate.now();
        this.estadoAsignacion = EstadoAsignacion.DEVUELTO;
        if (observacionesDevolucion != null && !observacionesDevolucion.isBlank()) {
            this.observaciones = (this.observaciones != null ? this.observaciones + " | " : "") + "Devolucion: " + observacionesDevolucion;
        }
        this.modificado = LocalDateTime.now();

        // Liberar el activo
        if (this.activo != null) {
            this.activo.liberarDeAsignacion();
            if (mantenimientoPendiente) this.activo.pasarAMantenimiento();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Activo getActivo() {
        return activo;
    }

    public void setActivo(Activo activo) {
        this.activo = activo;
    }

    public Usuario getUsuario() {
        return gestor;
    }

    public void setUsuario(Usuario usuario) {
        this.gestor = usuario;
    }

    public Empleado getEmpleado() { return empleado; }
    public void setEmpleado(Empleado empleado) { this.empleado = empleado; }
    public Usuario getGestor() { return gestor; }
    public void setGestor(Usuario gestor) { this.gestor = gestor; }
    public boolean isPrestamo() { return prestamo; }
    public void setPrestamo(boolean prestamo) { this.prestamo = prestamo; }
    public LocalDate getFechaLimiteDevolucion() { return fechaLimiteDevolucion; }
    public void setFechaLimiteDevolucion(LocalDate fechaLimiteDevolucion) { this.fechaLimiteDevolucion = fechaLimiteDevolucion; }

    public LocalDate getFechaAsignacion() {
        return fechaAsignacion;
    }

    public void setFechaAsignacion(LocalDate fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }

    public LocalDate getFechaDevolucion() {
        return fechaDevolucion;
    }

    public void setFechaDevolucion(LocalDate fechaDevolucion) {
        this.fechaDevolucion = fechaDevolucion;
    }

    public EstadoAsignacion getEstadoAsignacion() {
        return estadoAsignacion;
    }

    public void setEstadoAsignacion(EstadoAsignacion estadoAsignacion) {
        this.estadoAsignacion = estadoAsignacion;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public LocalDateTime getCreado() {
        return creado;
    }

    public void setCreado(LocalDateTime creado) {
        this.creado = creado;
    }

    public LocalDateTime getModificado() {
        return modificado;
    }

    public void setModificado(LocalDateTime modificado) {
        this.modificado = modificado;
    }
}
