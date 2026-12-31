package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.AsignacionFinalizadaException;
import org.example.assets.domain.exception.reglas.EmpleadoInactivoException;
import org.example.assets.domain.exception.reglas.FechaAsignacionInvalidaException;
import org.example.assets.domain.exception.reglas.FechaCompraInvalidaException;
import org.example.assets.domain.exception.reglas.FechaDevolucionInvalidaException;
import org.example.assets.domain.exception.reglas.FechaLimiteInvalidaException;
import org.example.assets.domain.exception.reglas.FechaLimiteSinPrestamoException;
import org.example.assets.domain.exception.reglas.GestorInactivoException;
import org.example.assets.domain.exception.reglas.PrestamoSinFechaLimiteException;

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
            throw new EmpleadoInactivoException("El empleado custodio debe existir y estar activo");
        }
        if (gestor == null || !gestor.isActivo()) {
            throw new GestorInactivoException("El gestor autenticado debe estar activo");
        }
        if (prestamo && fechaLimiteDevolucion == null) {
            throw new PrestamoSinFechaLimiteException("La fecha límite es obligatoria para préstamos");
        }
        if (!prestamo && fechaLimiteDevolucion != null) {
            throw new FechaLimiteSinPrestamoException("Solo los préstamos tienen fecha límite");
        }
        LocalDate hoy = LocalDate.now();
        LocalDate fecha = fechaAsignacion != null ? fechaAsignacion : hoy;
        if (fecha.isAfter(hoy)) {
            throw new FechaAsignacionInvalidaException("La fecha de asignación no puede ser futura");
        }
        if (activo.getFechaAdquisicion() != null && fecha.isBefore(activo.getFechaAdquisicion())) {
            throw new FechaAsignacionInvalidaException("La fecha de asignación no puede ser anterior a la compra del activo");
        }
        if (fechaLimiteDevolucion != null && fechaLimiteDevolucion.isBefore(fecha)) {
            throw new FechaLimiteInvalidaException("La fecha límite no puede ser anterior a la asignación");
        }
        if (fechaLimiteDevolucion != null && fechaLimiteDevolucion.isBefore(hoy)) {
            throw new FechaLimiteInvalidaException("La fecha límite del préstamo ya pasó");
        }

        // Valida que el activo este disponible y lo marca como asignado
        activo.marcarComoAsignado();

        LocalDateTime ahora = LocalDateTime.now();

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
     * Regla de Negocio: Finaliza la asignacion y devuelve el activo. Queda DISPONIBLE, salvo que
     * tenga un reporte pendiente o ya estuviera EN_MANTENIMIENTO: entonces sigue en mantenimiento.
     */
    public void registrarDevolucion(LocalDate fechaDevolucion, String observacionesDevolucion,
                                    boolean mantenimientoPendiente) {
        if (this.estadoAsignacion == EstadoAsignacion.DEVUELTO) {
            throw new AsignacionFinalizadaException("Esta asignación ya fue finalizada anteriormente");
        }
        this.fechaDevolucion = fechaDevolucionValida(fechaDevolucion);
        this.estadoAsignacion = EstadoAsignacion.DEVUELTO;
        if (observacionesDevolucion != null && !observacionesDevolucion.isBlank()) {
            this.observaciones = (this.observaciones != null ? this.observaciones + " | " : "") + "Devolucion: " + observacionesDevolucion;
        }
        this.modificado = LocalDateTime.now();

        // Liberar el activo
        if (this.activo != null) {
            boolean sigueEnMantenimiento = mantenimientoPendiente
                    || this.activo.getEstado() == EstadoActivo.EN_MANTENIMIENTO;
            this.activo.liberarDeAsignacion();
            if (sigueEnMantenimiento) this.activo.pasarAMantenimiento();
        }
    }

    /** Regla de Negocio: la devolución va entre la fecha de asignación y hoy. */
    private LocalDate fechaDevolucionValida(LocalDate fecha) {
        LocalDate hoy = LocalDate.now();
        if (fecha == null) {
            // Una asignación antigua pudo guardarse con fecha futura: igual debe poder devolverse.
            return fechaAsignacion != null && fechaAsignacion.isAfter(hoy) ? fechaAsignacion : hoy;
        }
        if (fecha.isAfter(hoy)) {
            throw new FechaDevolucionInvalidaException("La fecha de devolución no puede ser futura");
        }
        if (fechaAsignacion != null && fecha.isBefore(fechaAsignacion)) {
            throw new FechaDevolucionInvalidaException("La fecha de devolución no puede ser anterior a la asignación");
        }
        return fecha;
    }

    /** Regla de Negocio: al corregir la fecha de compra, no puede quedar después de la entrega al empleado. */
    public void validarFechaDeCompra(LocalDate anterior, LocalDate nueva) {
        if (nueva != null && !nueva.equals(anterior) && fechaAsignacion != null && nueva.isAfter(fechaAsignacion)) {
            throw new FechaCompraInvalidaException("La fecha de adquisición no puede ser posterior a la asignación del activo");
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
