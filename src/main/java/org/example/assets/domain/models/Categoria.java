package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.CategoriaConActivosException;
import org.example.assets.domain.exception.reglas.StockMinimoInvalidoException;
import org.example.assets.domain.exception.reglas.TasaDepreciacionInvalidaException;
import org.example.assets.domain.exception.reglas.VidaUtilInvalidaException;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Categoria {

    private Long id;
    private String codigo;
    private String nombre;
    private String descripcion;
    private Integer vidaUtilAnios;
    private BigDecimal tasaDepreciacionAnual;
    private Integer stockMinimo;
    private LocalDateTime creado;
    private LocalDateTime modificado;

    public Categoria() {
    }

    public Categoria(Long id, String codigo, String nombre, String descripcion, Integer vidaUtilAnios, BigDecimal tasaDepreciacionAnual, LocalDateTime creado, LocalDateTime modificado) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.vidaUtilAnios = vidaUtilAnios;
        this.tasaDepreciacionAnual = tasaDepreciacionAnual;
        this.creado = creado;
        this.modificado = modificado;
    }

    public static Categoria nueva(String codigo, String nombre, String descripcion, Integer vidaUtilAnios, BigDecimal tasaDepreciacionAnual) {
        LocalDateTime ahora = LocalDateTime.now();
        Categoria categoria = new Categoria(null, codigo, nombre, descripcion,
                vidaUtilAnios != null ? vidaUtilAnios : 5,
                tasaDepreciacionAnual != null ? tasaDepreciacionAnual : new BigDecimal("20.00"), ahora, ahora);
        categoria.stockMinimo = 1;
        return categoria;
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

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Integer getVidaUtilAnios() {
        return vidaUtilAnios;
    }

    public void setVidaUtilAnios(Integer vidaUtilAnios) {
        this.vidaUtilAnios = vidaUtilAnios;
    }

    public BigDecimal getTasaDepreciacionAnual() {
        return tasaDepreciacionAnual;
    }

    public void setTasaDepreciacionAnual(BigDecimal tasaDepreciacionAnual) {
        this.tasaDepreciacionAnual = tasaDepreciacionAnual;
    }

    public Integer getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(Integer stockMinimo) { this.stockMinimo = stockMinimo; }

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

    /** Valida los datos de la categoría antes de registrarla o actualizarla. */
    public void validar() {
        if (codigo == null || codigo.isBlank() || nombre == null || nombre.isBlank()) {
            throw new DatoInvalidoException("El código y el nombre de la categoría son obligatorios");
        }
        validarVidaUtil();
        validarTasaDepreciacion();
        validarStockMinimo();
    }

    /** Regla 1: la vida útil debe estar entre 1 y 50 años. */
    public void validarVidaUtil() {
        if (vidaUtilAnios == null || vidaUtilAnios < 1 || vidaUtilAnios > 50) {
            throw new VidaUtilInvalidaException("La vida útil de la categoría debe estar entre 1 y 50 años");
        }
    }

    /** Regla 2: la tasa de depreciación anual debe ser mayor a 0 % y no pasar de 100 %. */
    public void validarTasaDepreciacion() {
        if (tasaDepreciacionAnual == null
                || tasaDepreciacionAnual.compareTo(BigDecimal.ZERO) <= 0
                || tasaDepreciacionAnual.compareTo(new BigDecimal("100")) > 0) {
            throw new TasaDepreciacionInvalidaException("La tasa de depreciación anual debe ser mayor a 0 % y no pasar de 100 %");
        }
    }

    /** Regla 3: el stock mínimo no puede ser negativo. */
    public void validarStockMinimo() {
        if (stockMinimo == null || stockMinimo < 0) {
            throw new StockMinimoInvalidoException("El stock mínimo de la categoría no puede ser negativo");
        }
    }

    /** Regla 4: una categoría con activos asociados no se puede eliminar. */
    public void validarEliminacion(boolean tieneActivos) {
        if (tieneActivos) {
            throw new CategoriaConActivosException("No se puede eliminar la categoría '" + nombre + "' porque tiene activos asociados");
        }
    }
}
