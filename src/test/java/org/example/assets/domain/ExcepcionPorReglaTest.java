package org.example.assets.domain;

import org.example.assets.domain.exception.ActivoNoDisponibleException;
import org.example.assets.domain.exception.reglas.*;
import org.example.assets.domain.models.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrowsExactly;

/** Cada regla de negocio lanza su propia excepción. */
class ExcepcionPorReglaTest {

    private static final LocalDate HOY = LocalDate.now();
    private final Categoria categoria = categoria(3, "33", 1);

    private static Categoria categoria(int vida, String tasa, int stock) {
        Categoria c = Categoria.nueva("LAPT", "Laptops", null, vida, new BigDecimal(tasa));
        c.setStockMinimo(stock);
        return c;
    }

    private Activo activo(String costo, LocalDate compra, LocalDate garantia) {
        return Activo.nuevo("ACT-1", "Laptop", "Dell", "5450", "S-1", new BigDecimal(costo), "USD",
                compra, garantia, categoria);
    }

    private Activo activo(EstadoActivo estado) {
        Activo a = activo("890", HOY.minusDays(10), null);
        a.setEstado(estado);
        return a;
    }

    private static Empleado empleado(boolean activo) {
        return new Empleado(1L, 1L, "1710034065", "Ana", "Vega", "Analista", activo, null);
    }

    private static Usuario gestor(boolean activo) {
        Usuario u = new Usuario();
        u.setRol(Rol.GESTOR);
        u.setActivo(activo);
        return u;
    }

    private Asignacion asignar(boolean empleadoActivo, boolean gestorActivo, LocalDate fecha,
                               boolean prestamo, LocalDate limite) {
        return Asignacion.nueva(activo(EstadoActivo.DISPONIBLE), empleado(empleadoActivo), gestor(gestorActivo),
                fecha, prestamo, limite, null);
    }

    private static void lanza(Class<? extends Throwable> excepcion, Executable accion) {
        assertThrowsExactly(excepcion, accion);
    }

    @Test void activo() {
        lanza(CostoInvalidoException.class, () -> activo("0", HOY, null));
        lanza(FechaCompraInvalidaException.class, () -> activo("1", HOY.plusDays(1), null));
        lanza(GarantiaInvalidaException.class, () -> activo("1", HOY, HOY));
        lanza(ActivoNoDisponibleException.class, () -> activo(EstadoActivo.DE_BAJA).marcarComoAsignado());
        lanza(ActivoNoEstaEnMantenimientoException.class, () -> activo(EstadoActivo.DISPONIBLE).retomarAsignacion());
        lanza(ReactivacionNoPermitidaException.class, () -> activo(EstadoActivo.DE_BAJA).liberarDeAsignacion());
        lanza(ActivoDadoDeBajaException.class, () -> activo(EstadoActivo.DE_BAJA).pasarAMantenimiento());
    }

    @Test void asignacion() {
        lanza(EmpleadoInactivoException.class, () -> asignar(false, true, HOY, false, null));
        lanza(GestorInactivoException.class, () -> asignar(true, false, HOY, false, null));
        lanza(PrestamoSinFechaLimiteException.class, () -> asignar(true, true, HOY, true, null));
        lanza(FechaLimiteSinPrestamoException.class, () -> asignar(true, true, HOY, false, HOY));
        lanza(FechaAsignacionInvalidaException.class, () -> asignar(true, true, HOY.plusDays(1), false, null));
        lanza(FechaAsignacionInvalidaException.class, () -> asignar(true, true, HOY.minusDays(20), false, null));
        lanza(FechaLimiteInvalidaException.class, () -> asignar(true, true, HOY, true, HOY.minusDays(1)));
        Asignacion entregada = asignar(true, true, HOY, false, null);
        lanza(FechaDevolucionInvalidaException.class, () -> entregada.registrarDevolucion(HOY.plusDays(1), null, false));
        entregada.registrarDevolucion(HOY, null, false);
        lanza(AsignacionFinalizadaException.class, () -> entregada.registrarDevolucion(HOY, null, false));
    }

    @Test void departamentoYCategoria() {
        Departamento d = Departamento.nuevo("DEP", "Ventas", "A", "1", new BigDecimal("1000"));
        d.setValorActualActivos(new BigDecimal("400"));
        lanza(PresupuestoInsuficienteException.class,
                () -> d.validarPresupuestoDisponible(new BigDecimal("400"), new BigDecimal("700")));
        lanza(PresupuestoMenorAlConsumoException.class, () -> d.validarNuevoPresupuesto(new BigDecimal("300")));
        lanza(DepartamentoConEmpleadosException.class, () -> d.validarEliminacion(true));
        lanza(VidaUtilInvalidaException.class, () -> categoria(60, "20", 1).validar());
        lanza(TasaDepreciacionInvalidaException.class, () -> categoria(5, "120", 1).validar());
        lanza(StockMinimoInvalidoException.class, () -> categoria(5, "20", -1).validar());
        lanza(CategoriaConActivosException.class, () -> categoria.validarEliminacion(true));
    }

    @Test void empleadoYMantenimiento() {
        Empleado malaCedula = empleado(true);
        malaCedula.setCedula("1234567890");
        lanza(CedulaInvalidaException.class, malaCedula::validar);
        Activo libre = activo(EstadoActivo.DISPONIBLE);
        lanza(ReportanteInactivoException.class,
                () -> Mantenimiento.reportar(libre, empleado(false), TipoMantenimiento.CORRECTIVO, "Falla"));
        lanza(ActivoDadoDeBajaException.class, () -> Mantenimiento.reportar(activo(EstadoActivo.DE_BAJA),
                empleado(true), TipoMantenimiento.CORRECTIVO, "Falla"));
        lanza(ReportanteNoAutorizadoException.class, () -> Mantenimiento.validarReportante(1L, 2L));
        lanza(ActivoConReporteAbiertoException.class, () -> Mantenimiento.validarSinReporteAbierto(true));
        Mantenimiento m = Mantenimiento.reportar(libre, empleado(true), TipoMantenimiento.CORRECTIVO, "Falla");
        lanza(CambioEstadoInvalidoException.class, () -> m.cambiarEstado(EstadoMantenimiento.RESUELTO, gestor(true)));
        m.cambiarEstado(EstadoMantenimiento.EN_PROCESO, gestor(true));
        m.cambiarEstado(EstadoMantenimiento.RESUELTO, gestor(true));
        lanza(MantenimientoResueltoException.class,
                () -> m.cambiarEstado(EstadoMantenimiento.EN_PROCESO, gestor(true)));
    }
}
