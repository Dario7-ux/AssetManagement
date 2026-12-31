package org.example.assets.infraestructure.controllers.dtos;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Depreciacion;
import org.example.assets.domain.models.DepreciacionActivo;
import org.example.assets.domain.models.EstadoActivo;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Fila de la lista de depreciación. */
public record DepreciacionActivoResponse(
        Long activoId,
        String codigoInventario,
        String nombre,
        String categoria,
        EstadoActivo estado,
        LocalDate fechaAdquisicion,
        LocalDate finVidaUtil,
        BigDecimal costoAdquisicion,
        BigDecimal tasaAnual,
        Integer vidaUtilAnios,
        BigDecimal depreciacionAcumulada,
        BigDecimal valorActual) {

    public static DepreciacionActivoResponse de(DepreciacionActivo fila) {
        Activo a = fila.activo();
        Depreciacion d = fila.depreciacion();
        return new DepreciacionActivoResponse(a.getId(), a.getCodigoInventario(), a.getNombre(),
                a.getCategoria().getNombre(), a.getEstado(), d.fechaAdquisicion(), d.finVidaUtil(),
                d.costoAdquisicion(), d.tasaAnual(), d.vidaUtilAnios(), d.depreciacionAcumulada(), d.valorActual());
    }
}
