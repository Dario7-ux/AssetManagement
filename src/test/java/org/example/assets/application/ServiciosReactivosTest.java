package org.example.assets.application;

import org.example.assets.domain.models.Empleado;
import org.example.assets.domain.models.Departamento;
import org.example.assets.domain.models.Asignacion;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.application.ports.out.*;
import org.example.assets.application.services.ActivoService;
import org.example.assets.application.services.DepreciacionService;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Categoria;
import org.example.assets.domain.models.PeriodoDepreciacion;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ServiciosReactivosTest {

    private final Categoria categoria = new Categoria(1L, "VEHI", "Vehiculos", null, 5, new BigDecimal("20"), null, null);

    @Test
    void historialEmiteUnElementoPorAnio() {
        Activo activo = Activo.nuevo("A-1", "Camioneta", null, null, "S-1", new BigDecimal("20000"), "USD",
                LocalDate.parse("2024-01-01"), null, categoria);
        when(activos.buscarPorId(1L)).thenReturn(Mono.just(activo));
        Clock reloj = Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC);
        DepreciacionService servicio = new DepreciacionService(activos, reloj);

        StepVerifier.create(servicio.historialAnual(1L).map(PeriodoDepreciacion::anio))
                .expectNext(2024, 2025, 2026)
                .verifyComplete();
    }

    @Test
    void activoInexistenteTerminaEnError() {
        when(activos.buscarPorId(99L)).thenReturn(Mono.empty());
        DepreciacionService servicio = new DepreciacionService(activos, Clock.systemUTC());

        StepVerifier.create(servicio.consultar(99L)).verifyError(RecursoNoEncontradoException.class);
    }

    private final ActivoRepositoryPort activos = mock(ActivoRepositoryPort.class);
    private final TipoCambioPort cambio = mock(TipoCambioPort.class);
    private final AsignacionRepositoryPort asignaciones = mock(AsignacionRepositoryPort.class);
    private final DepartamentoRepositoryPort departamentos = mock(DepartamentoRepositoryPort.class);

    private ActivoService activoService() {
        CategoriaRepositoryPort categorias = mock(CategoriaRepositoryPort.class);
        when(categorias.buscarPorId(1L)).thenReturn(Mono.just(categoria));
        when(activos.guardar(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        when(activos.buscarPorCodigoInventario(any())).thenReturn(Mono.empty());
        when(activos.buscarPorNumeroSerie(any())).thenReturn(Mono.empty());
        when(activos.buscarPorIdConBloqueo(5L)).thenAnswer(i -> activos.buscarPorId(5L));
        when(asignaciones.buscarActivaPorActivoId(any())).thenReturn(Mono.empty());
        return new ActivoService(activos, asignaciones,
                mock(MantenimientoRepositoryPort.class), categorias, cambio, departamentos);
    }

    private Activo moto(String costo, String moneda) {
        return Activo.nuevo("A-1", "Moto", null, null, "S-1", new BigDecimal(costo), moneda,
                LocalDate.parse("2026-01-01"), null, categoria);
    }

    private static void enDolares(Activo activo, String costo) {
        assertEquals("USD", activo.getMoneda());
        assertEquals(0, new BigDecimal(costo).compareTo(activo.getCostoAdquisicion()));
    }

    @Test
    void registrarConvierteLaMonedaExtranjeraYGuardaEnDolares() {
        when(cambio.convertir(new BigDecimal("100"), "EUR", "USD")).thenReturn(Mono.just(new BigDecimal("110.00")));

        StepVerifier.create(activoService().registrar("A-1", "Moto", null, null, "S-1", new BigDecimal("100"),
                        "eur", LocalDate.parse("2026-01-01"), null, 1L))
                .assertNext(a -> enDolares(a, "110.00"))
                .verifyComplete();
    }

    @Test
    void editarConOtraMonedaConvierteElCosto() {
        when(activos.buscarPorId(5L)).thenReturn(Mono.just(moto("80", "USD")));
        when(cambio.convertir(new BigDecimal("100"), "EUR", "USD")).thenReturn(Mono.just(new BigDecimal("110.00")));

        StepVerifier.create(activoService().actualizar(5L, moto("100", "EUR")))
                .assertNext(a -> enDolares(a, "110.00"))
                .verifyComplete();
    }

    @Test
    void editarUnActivoAntiguoEnEurosNoConvierteDosVeces() {
        when(activos.buscarPorId(5L)).thenReturn(Mono.just(moto("110.00", "EUR")));

        StepVerifier.create(activoService().actualizar(5L, moto("110", "EUR")))
                .assertNext(a -> enDolares(a, "110"))
                .verifyComplete();
        verifyNoInteractions(cambio);
    }

    @Test
    void siFallaElTipoDeCambioNoSeGuardaNada() {
        when(activos.buscarPorId(5L)).thenReturn(Mono.just(moto("80", "USD")));
        when(cambio.convertir(any(), any(), any())).thenReturn(Mono.error(new DatoInvalidoException("sin tasa")));

        StepVerifier.create(activoService().actualizar(5L, moto("100", "EUR")))
                .verifyError(DatoInvalidoException.class);
        verify(activos, never()).guardar(any());
    }

    /** Activo de 900 asignado en un departamento con tope de 1000. */
    private ActivoService conActivoAsignado(Departamento departamento, String consumoFinal) {
        ActivoService servicio = activoService();
        departamento.setId(3L);
        Empleado empleado = new Empleado();
        empleado.setDepartamento(departamento);
        Asignacion asignacion = new Asignacion();
        asignacion.setEmpleado(empleado);
        when(activos.buscarPorId(5L)).thenReturn(Mono.just(moto("900", "USD")));
        when(asignaciones.buscarActivaPorActivoId(any())).thenReturn(Mono.just(asignacion));
        when(asignaciones.sumarCostoActivasPorDepartamento(3L))
                .thenReturn(Mono.just(new BigDecimal("900")), Mono.just(new BigDecimal(consumoFinal)));
        when(departamentos.buscarPorIdConBloqueo(3L)).thenReturn(Mono.just(departamento));
        when(departamentos.guardar(any())).thenAnswer(i -> Mono.just(i.getArgument(0)));
        return servicio;
    }

    @Test
    void subirElCostoDeUnActivoAsignadoRespetaElPresupuesto() {
        Departamento departamento = Departamento.nuevo("D", "D", null, null, new BigDecimal("1000"));

        StepVerifier.create(conActivoAsignado(departamento, "900").actualizar(5L, moto("1001", "USD")))
                .verifyError(ReglaNegocioException.class);
        verify(activos, never()).guardar(any());
    }

    @Test
    void cambiarElCostoDeUnActivoAsignadoActualizaLoConsumido() {
        Departamento departamento = Departamento.nuevo("D", "D", null, null, new BigDecimal("1000"));

        StepVerifier.create(conActivoAsignado(departamento, "1000").actualizar(5L, moto("1000", "USD")))
                .expectNextCount(1).verifyComplete();
        assertEquals(new BigDecimal("1000"), departamento.getValorActualActivos());
    }
}
