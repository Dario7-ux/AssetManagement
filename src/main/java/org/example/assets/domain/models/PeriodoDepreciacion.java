package org.example.assets.domain.models;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Depreciación de un activo durante un año calendario, medida hasta la fecha de corte. */
public record PeriodoDepreciacion(
        int anio,
        LocalDate fechaCorte,
        BigDecimal depreciacionAnual,
        BigDecimal depreciacionAcumulada,
        BigDecimal valorEnLibros,
        BigDecimal porcentajeRestante) {
}
