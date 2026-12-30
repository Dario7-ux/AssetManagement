package org.example.assets.domain.models;

import org.example.assets.domain.exception.DatoInvalidoException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Depreciación en línea recta de un activo, año por año, desde su adquisición hasta la fecha de consulta.
 * Usa la tasa anual y la vida útil de la categoría del activo.
 */
public record Depreciacion(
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
        List<PeriodoDepreciacion> periodos) {

    private static final BigDecimal CIEN = new BigDecimal("100");
    /** Tasas redondeadas (33.33 % x 3 años = 99.99 %) se consideran depreciación completa. */
    private static final BigDecimal COBERTURA_COMPLETA = new BigDecimal("99");

    public static Depreciacion calcular(Activo activo, LocalDate hoy) {
        if (activo == null || hoy == null) {
            throw new DatoInvalidoException("El activo y la fecha de cálculo son obligatorios");
        }
        if (activo.getCostoAdquisicion() == null || activo.getFechaAdquisicion() == null) {
            throw new DatoInvalidoException("El activo no tiene costo o fecha de adquisición");
        }
        Categoria categoria = activo.getCategoria();
        if (categoria == null || categoria.getTasaDepreciacionAnual() == null
                || categoria.getVidaUtilAnios() == null) {
            throw new DatoInvalidoException("La categoría del activo no define tasa de depreciación y vida útil");
        }

        BigDecimal costo = activo.getCostoAdquisicion().setScale(2, RoundingMode.HALF_UP);
        LocalDate compra = activo.getFechaAdquisicion();
        BigDecimal tasa = categoria.getTasaDepreciacionAnual();
        int vidaUtil = categoria.getVidaUtilAnios();

        List<PeriodoDepreciacion> periodos = new ArrayList<>();
        BigDecimal acumulada = BigDecimal.ZERO.setScale(2);
        for (int anio = compra.getYear(); !compra.isAfter(hoy) && anio <= hoy.getYear(); anio++) {
            LocalDate cierre = LocalDate.of(anio, 12, 31);
            LocalDate corte = cierre.isAfter(hoy) ? hoy : cierre;
            BigDecimal acumuladaAlCorte = acumuladaAl(corte, compra, costo, tasa, vidaUtil);
            BigDecimal valor = costo.subtract(acumuladaAlCorte);
            periodos.add(new PeriodoDepreciacion(anio, corte, acumuladaAlCorte.subtract(acumulada),
                    acumuladaAlCorte, valor, porcentaje(valor, costo)));
            acumulada = acumuladaAlCorte;
        }

        BigDecimal valorActual = costo.subtract(acumulada);
        return new Depreciacion(activo.getId(), compra, hoy, compra.plusYears(vidaUtil), costo, tasa, vidaUtil,
                acumulada, valorActual, valorActual.signum() == 0, List.copyOf(periodos));
    }

    private static BigDecimal acumuladaAl(LocalDate corte, LocalDate compra, BigDecimal costo,
                                          BigDecimal tasa, int vidaUtil) {
        // El día de corte cuenta completo: del 1 de enero al 31 de diciembre es un año exacto.
        LocalDate fin = corte.plusDays(1);
        boolean vidaUtilCumplida = !fin.isBefore(compra.plusYears(vidaUtil));
        if (vidaUtilCumplida && tasa.multiply(BigDecimal.valueOf(vidaUtil)).compareTo(COBERTURA_COMPLETA) >= 0) {
            return costo;
        }
        return costo.multiply(tasa).multiply(aniosTranscurridos(compra, fin))
                .divide(CIEN, 2, RoundingMode.HALF_UP)
                .min(costo);
    }

    private static BigDecimal aniosTranscurridos(LocalDate inicio, LocalDate fin) {
        long completos = ChronoUnit.YEARS.between(inicio, fin);
        LocalDate aniversario = inicio.plusYears(completos);
        long dias = ChronoUnit.DAYS.between(aniversario, fin);
        long diasDelAnio = ChronoUnit.DAYS.between(aniversario, inicio.plusYears(completos + 1));
        return BigDecimal.valueOf(completos).add(
                BigDecimal.valueOf(dias).divide(BigDecimal.valueOf(diasDelAnio), 10, RoundingMode.HALF_UP));
    }

    private static BigDecimal porcentaje(BigDecimal valor, BigDecimal costo) {
        return costo.signum() == 0 ? BigDecimal.ZERO.setScale(2)
                : valor.multiply(CIEN).divide(costo, 2, RoundingMode.HALF_UP);
    }
}
