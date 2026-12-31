package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.CambioDepartamentoNoPermitidoException;
import org.example.assets.domain.exception.reglas.CedulaInvalidaException;
import org.example.assets.domain.exception.reglas.EmpleadoConActivosAsignadosException;
import org.example.assets.domain.exception.reglas.EmpleadoConCuentaException;
import org.example.assets.domain.exception.reglas.EmpleadoConHistorialException;
import org.example.assets.domain.exception.reglas.UltimoAdministradorException;

public class Empleado {
    private Long id;
    private Long departamentoId;
    private String cedula;
    private String nombres;
    private String apellidos;
    private String cargo;
    private boolean activo;
    private Departamento departamento;

    public Empleado() {
    }

    public Empleado(Long id, Long departamentoId, String cedula, String nombres, String apellidos,
                    String cargo, boolean activo, Departamento departamento) {
        this.id = id;
        this.departamentoId = departamentoId;
        this.cedula = cedula;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.cargo = cargo;
        this.activo = activo;
        this.departamento = departamento;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getDepartamentoId() { return departamentoId; }
    public void setDepartamentoId(Long departamentoId) { this.departamentoId = departamentoId; }
    public String getCedula() { return cedula; }
    public void setCedula(String cedula) { this.cedula = cedula; }
    public String getNombres() { return nombres; }
    public void setNombres(String nombres) { this.nombres = nombres; }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = apellidos; }
    public String getCargo() { return cargo; }
    public void setCargo(String cargo) { this.cargo = cargo; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public Departamento getDepartamento() { return departamento; }
    public void setDepartamento(Departamento departamento) {
        this.departamento = departamento;
        this.departamentoId = departamento != null ? departamento.getId() : null;
    }

    // ===================== Reglas de negocio =====================

    /** Valida los datos obligatorios del empleado y el formato de su cédula. */
    public void validar() {
        if (cedula == null || cedula.isBlank() || nombres == null || nombres.isBlank()
                || apellidos == null || apellidos.isBlank() || departamentoId == null) {
            throw new DatoInvalidoException("Cédula, nombres, apellidos y departamento son obligatorios");
        }
        validarCedula();
    }

    /**
     * Regla 1: la cédula debe ser una cédula ecuatoriana válida:
     * 10 dígitos, provincia 01-24 (o 30 para ecuatorianos en el exterior),
     * tercer dígito menor a 6 y dígito verificador correcto (módulo 10).
     */
    public void validarCedula() {
        if (!esCedulaValida(cedula)) {
            throw new CedulaInvalidaException("La cédula ingresada no es una cédula ecuatoriana válida");
        }
    }

    public static boolean esCedulaValida(String valor) {
        if (valor == null) return false;
        String c = valor.trim();
        if (!c.matches("\\d{10}")) return false;
        int provincia = Integer.parseInt(c.substring(0, 2));
        if ((provincia < 1 || provincia > 24) && provincia != 30) return false;
        if (c.charAt(2) - '0' >= 6) return false;
        int suma = 0;
        for (int i = 0; i < 9; i++) {
            int producto = (c.charAt(i) - '0') * (i % 2 == 0 ? 2 : 1);
            suma += producto > 9 ? producto - 9 : producto;
        }
        int verificador = (10 - suma % 10) % 10;
        return verificador == c.charAt(9) - '0';
    }

    /**
     * Regla 2: un empleado con activos asignados no puede desactivarse ni cambiar de departamento
     * (los activos cuentan en el presupuesto de su departamento).
     */
    public void validarCambios(Empleado cambios, boolean tieneActivosAsignados) {
        if (!tieneActivosAsignados || cambios == null) return;
        if (this.activo && !cambios.isActivo()) {
            throw new EmpleadoConActivosAsignadosException("No se puede desactivar un empleado que tiene activos asignados; primero registra la devolución");
        }
        if (this.departamentoId != null && !this.departamentoId.equals(cambios.getDepartamentoId())) {
            throw new CambioDepartamentoNoPermitidoException("No se puede cambiar de departamento a un empleado que tiene activos asignados");
        }
    }

    /** Regla 4: no se desactiva al empleado del último administrador, porque nadie podría administrar el sistema. */
    public void validarDesactivacion(Empleado cambios, boolean esUltimoAdministrador) {
        if (esUltimoAdministrador && this.activo && !cambios.isActivo()) {
            throw new UltimoAdministradorException("No se puede desactivar al empleado del último administrador activo");
        }
    }

    /** Regla 3: un empleado con cuenta o historial no se puede eliminar. */
    public void validarEliminacion(boolean tieneCuenta, boolean tieneHistorial) {
        if (tieneCuenta) {
            throw new EmpleadoConCuentaException("No se puede eliminar un empleado que tiene una cuenta de usuario vinculada");
        }
        if (tieneHistorial) {
            throw new EmpleadoConHistorialException("No se puede eliminar un empleado con historial de asignaciones o mantenimientos");
        }
    }
}
