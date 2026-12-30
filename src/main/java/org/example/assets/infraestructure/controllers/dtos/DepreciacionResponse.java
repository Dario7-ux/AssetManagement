package org.example.assets.infraestructure.controllers.dtos;

import org.example.assets.domain.models.Depreciacion;
import org.example.assets.domain.models.PeriodoDepreciacion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DepreciacionResponse(
        Long activoId,
        LocalDate fechaAdquisicion,
        LocalDate fechaCalculo,
        LocalDate finVidaUtil,
        BigDecimal costoAdquisicion,
        BigDecimal tasaAnual,
        Integer vidaUtilAnios,
        BigDecimal depreciacionAcumulada,
        BigDecimal valorActual,
        boolean totalmenteDepreciado,
        List<Periodo> periodos) {

    public record Periodo(
            int anio,
            LocalDate fechaCorte,
            BigDecimal depreciacionAnual,
            BigDecimal depreciacionAcumulada,
            BigDecimal valorEnLibros,
            BigDecimal porcentajeRestante) {

        public static Periodo de(PeriodoDepreciacion p) {
            return new Periodo(p.anio(), p.fechaCorte(), p.depreciacionAnual(), p.depreciacionAcumulada(),
                    p.valorEnLibros(), p.porcentajeRestante());
        }
    }

    public static DepreciacionResponse de(Depreciacion d) {
        return new DepreciacionResponse(d.activoId(), d.fechaAdquisicion(), d.fechaCalculo(), d.finVidaUtil(),
                d.costoAdquisicion(), d.tasaAnual(), d.vidaUtilAnios(), d.depreciacionAcumulada(),
                d.valorActual(), d.totalmenteDepreciado(), d.periodos().stream().map(Periodo::de).toList());
    }
}
