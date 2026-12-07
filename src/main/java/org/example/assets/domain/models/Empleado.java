package org.example.assets.domain.models;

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
}
