package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.DepartamentoConEmpleadosException;
import org.example.assets.domain.exception.reglas.PresupuestoInsuficienteException;
import org.example.assets.domain.exception.reglas.PresupuestoMenorAlConsumoException;


import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Departamento {

    private Long id;
    private String codigo;
    private String nombre;
    private String edificio;
    private String piso;
    private BigDecimal presupuestoMaximo;
    private BigDecimal valorActualActivos;
    private LocalDateTime creado;
    private LocalDateTime modificado;

    public Departamento() {
    }

    public Departamento(Long id, String codigo, String nombre, String edificio, String piso,
                        BigDecimal presupuestoMaximo, BigDecimal valorActualActivos,
                        LocalDateTime creado, LocalDateTime modificado) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.edificio = edificio;
        this.piso = piso;
        this.presupuestoMaximo = presupuestoMaximo != null ? presupuestoMaximo : BigDecimal.ZERO;
        this.valorActualActivos = valorActualActivos != null ? valorActualActivos : BigDecimal.ZERO;
        this.creado = creado;
        this.modificado = modificado;
    }

    public static Departamento nuevo(String codigo, String nombre, String edificio, String piso, BigDecimal presupuestoMaximo) {
        LocalDateTime ahora = LocalDateTime.now();
        BigDecimal limite = (presupuestoMaximo != null && presupuestoMaximo.compareTo(BigDecimal.ZERO) > 0)
                ? presupuestoMaximo
                : new BigDecimal("50000.00");
        return new Departamento(null, codigo, nombre, edificio, piso, limite, BigDecimal.ZERO, ahora, ahora);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getEdificio() {
        return edificio;
    }

    public void setEdificio(String edificio) {
        this.edificio = edificio;
    }

    public String getPiso() {
        return piso;
    }

    public void setPiso(String piso) {
        this.piso = piso;
    }

    public BigDecimal getPresupuestoMaximo() {
        return presupuestoMaximo;
    }

    public void setPresupuestoMaximo(BigDecimal presupuestoMaximo) {
        this.presupuestoMaximo = presupuestoMaximo;
    }

    public BigDecimal getValorActualActivos() {
        return valorActualActivos;
    }

    public void setValorActualActivos(BigDecimal valorActualActivos) {
        this.valorActualActivos = valorActualActivos;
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

    // ===================== Reglas de negocio =====================

    /** Valida los datos obligatorios del departamento. */
    public void validar() {
        if (codigo == null || codigo.isBlank() || nombre == null || nombre.isBlank()) {
            throw new DatoInvalidoException("El código y el nombre del departamento son obligatorios");
        }
    }

    /**
     * Regla 1: el costo de un activo nuevo no puede superar el presupuesto disponible
     * (presupuesto máximo menos lo ya consumido en activos asignados).
     */
    public void validarPresupuestoDisponible(BigDecimal consumido, BigDecimal costoActivo) {
        if (presupuestoMaximo == null || presupuestoMaximo.signum() <= 0) return;
        BigDecimal costo = costoActivo != null ? costoActivo : BigDecimal.ZERO;
        BigDecimal usado = consumido != null ? consumido : BigDecimal.ZERO;
        BigDecimal disponible = presupuestoMaximo.subtract(usado).max(BigDecimal.ZERO);
        if (costo.compareTo(disponible) > 0) {
            throw new PresupuestoInsuficienteException(String.format(
                    "El departamento %s no tiene presupuesto suficiente: disponible %s USD, costo del activo %s USD",
                    nombre, dinero(disponible), dinero(costo)));
        }
    }

    /** Regla 2: el presupuesto máximo no puede quedar por debajo de lo ya invertido en activos. */
    public void validarNuevoPresupuesto(BigDecimal nuevoPresupuesto) {
        BigDecimal usado = valorActualActivos != null ? valorActualActivos : BigDecimal.ZERO;
        if (nuevoPresupuesto != null && nuevoPresupuesto.compareTo(usado) < 0) {
            throw new PresupuestoMenorAlConsumoException(String.format(
                    "El presupuesto no puede ser menor a lo ya invertido en activos (%s USD)", dinero(usado)));
        }
    }

    /** Regla 3: un departamento con empleados no se puede eliminar. */
    public void validarEliminacion(boolean tieneEmpleados) {
        if (tieneEmpleados) {
            throw new DepartamentoConEmpleadosException("No se puede eliminar el departamento '" + nombre + "' porque tiene empleados asociados");
        }
    }

    private static String dinero(BigDecimal valor) {
        return valor.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
    }
}
