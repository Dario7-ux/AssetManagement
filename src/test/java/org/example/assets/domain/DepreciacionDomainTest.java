package org.example.assets.domain;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Categoria;
import org.example.assets.domain.models.Depreciacion;
import org.example.assets.domain.models.PeriodoDepreciacion;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DepreciacionDomainTest {

    private static Depreciacion calcular(String costo, String tasa, int vida, String compra, String hoy) {
        Categoria categoria = Categoria.nueva("C", "Categoria", null, vida, new BigDecimal(tasa));
        Activo activo = Activo.nuevo("A-1", "Activo", null, null, "S-1", new BigDecimal(costo), "USD",
                LocalDate.parse("2000-01-01"), null, categoria);
        // Se cambia después de crearlo: así también se prueban datos antiguos con compra futura.
        activo.setFechaAdquisicion(LocalDate.parse(compra));
        return Depreciacion.calcular(activo, LocalDate.parse(hoy));
    }

    @Test
    void vehiculoDe2010LlegaACeroYMuestraTodosLosAniosHastaHoy() {
        Depreciacion d = calcular("20000", "20", 5, "2010-01-01", "2026-12-29");

        assertEquals(17, d.periodos().size());
        assertEquals(2010, d.periodos().getFirst().anio());
        assertEquals(2026, d.periodos().getLast().anio());
        assertEquals(java.util.List.of("80.00", "60.00", "40.00", "20.00", "0.00", "0.00"),
                d.periodos().stream().limit(6).map(p -> p.porcentajeRestante().toPlainString()).toList());
        assertTrue(d.totalmenteDepreciado());
        assertEquals(new BigDecimal("0.00"), d.valorActual());
    }

    @Test
    void compraAMitadDeAnioProrrateaElPrimerAnioYElActual() {
        Depreciacion d = calcular("1000", "20", 5, "2025-07-01", "2026-06-30");

        // 184 de 365 días en 2025; el 30 de junio de 2026 se completa el primer año.
        assertEquals(new BigDecimal("100.82"), d.periodos().getFirst().depreciacionAnual());
        assertEquals(LocalDate.parse("2026-06-30"), d.periodos().getLast().fechaCorte());
        assertEquals(new BigDecimal("800.00"), d.valorActual());
        assertFalse(d.totalmenteDepreciado());
    }

    @Test
    void equipoDeComputoQuedaEnCeroAlCumplirTresAniosPeseAlRedondeoDeLaTasa() {
        Depreciacion d = calcular("2500", "33.33", 3, "2023-01-01", "2025-12-31");

        assertEquals(new BigDecimal("0.00"), d.valorActual());
        assertEquals(LocalDate.parse("2026-01-01"), d.finVidaUtil());
    }

    @Test
    void laSumaDeLosAniosEsIgualALaAcumulada() {
        Depreciacion d = calcular("3199.99", "33.33", 3, "2024-02-29", "2026-12-29");

        BigDecimal suma = d.periodos().stream().map(PeriodoDepreciacion::depreciacionAnual)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, suma.compareTo(d.depreciacionAcumulada()));
        assertEquals(0, d.costoAdquisicion().compareTo(d.depreciacionAcumulada().add(d.valorActual())));
    }

    @Test
    void compraFuturaNoTieneDepreciacion() {
        Depreciacion d = calcular("1000", "20", 5, "2027-01-15", "2026-12-29");

        assertTrue(d.periodos().isEmpty());
        assertEquals(new BigDecimal("1000.00"), d.valorActual());
    }
}
