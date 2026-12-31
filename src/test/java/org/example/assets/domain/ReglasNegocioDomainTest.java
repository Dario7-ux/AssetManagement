package org.example.assets.domain;

import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ReglasNegocioDomainTest {

    // ---------- Categoría ----------
    private Categoria categoria(int vida, String tasa, int stock) {
        Categoria c = Categoria.nueva("CAT-0001", "Equipos", null, vida, new BigDecimal(tasa));
        c.setStockMinimo(stock);
        return c;
    }

    @Test void categoriaValida() { assertDoesNotThrow(() -> categoria(5, "20", 1).validar()); }
    @Test void categoriaVidaUtilFueraDeRango() { assertThrows(ReglaNegocioException.class, () -> categoria(60, "20", 1).validar()); }
    @Test void categoriaTasaMayorA100() { assertThrows(ReglaNegocioException.class, () -> categoria(5, "120", 1).validar()); }
    @Test void categoriaStockNegativo() { assertThrows(ReglaNegocioException.class, () -> categoria(5, "20", -1).validar()); }
    @Test void categoriaConActivosNoSeElimina() { assertThrows(ReglaNegocioException.class, () -> categoria(5, "20", 1).validarEliminacion(true)); }

    // ---------- Departamento ----------
    private Departamento departamento() {
        Departamento d = Departamento.nuevo("DEP-0001", "Sistemas", "A", "1", new BigDecimal("1000"));
        d.setValorActualActivos(new BigDecimal("400"));
        return d;
    }

    @Test void departamentoSinPresupuestoSuficiente() {
        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class,
                () -> departamento().validarPresupuestoDisponible(new BigDecimal("900"), new BigDecimal("200")));
        assertTrue(ex.getMessage().contains("100.00"));
    }
    @Test void departamentoConPresupuestoSuficiente() {
        assertDoesNotThrow(() -> departamento().validarPresupuestoDisponible(new BigDecimal("800"), new BigDecimal("200")));
    }
    @Test void departamentoPresupuestoMenorALoInvertido() {
        assertThrows(ReglaNegocioException.class, () -> departamento().validarNuevoPresupuesto(new BigDecimal("300")));
    }
    @Test void departamentoConEmpleadosNoSeElimina() {
        assertThrows(ReglaNegocioException.class, () -> departamento().validarEliminacion(true));
    }

    // ---------- Empleado ----------
    private Empleado empleado(String cedula, boolean activo, Long departamentoId) {
        return new Empleado(1L, departamentoId, cedula, "Ana", "Pérez", "Analista", activo, null);
    }

    @Test void empleadoCedulaValida() { assertDoesNotThrow(() -> empleado("1710034065", true, 1L).validar()); }
    @Test void empleadoCedulaInvalida() { assertThrows(ReglaNegocioException.class, () -> empleado("17A23", true, 1L).validar()); }
    @Test void cedulaEcuatoriana() {
        assertTrue(Empleado.esCedulaValida("1710034065"));
        assertTrue(Empleado.esCedulaValida("0926687856"));
        assertFalse(Empleado.esCedulaValida("1710034066")); // dígito verificador incorrecto
        assertFalse(Empleado.esCedulaValida("2510034065")); // provincia inexistente
        assertFalse(Empleado.esCedulaValida("1770034065")); // tercer dígito mayor a 5
    }
    @Test void empleadoConActivosNoSeDesactiva() {
        assertThrows(ReglaNegocioException.class,
                () -> empleado("1710034065", true, 1L).validarCambios(empleado("1710034065", false, 1L), true));
    }
    @Test void empleadoConActivosNoCambiaDeDepartamento() {
        assertThrows(ReglaNegocioException.class,
                () -> empleado("1710034065", true, 1L).validarCambios(empleado("1710034065", true, 2L), true));
    }
    @Test void empleadoSinActivosPuedeCambiar() {
        assertDoesNotThrow(() -> empleado("1710034065", true, 1L).validarCambios(empleado("1710034065", false, 2L), false));
    }
    @Test void empleadoConCuentaNoSeElimina() {
        assertThrows(ReglaNegocioException.class, () -> empleado("1710034065", true, 1L).validarEliminacion(true, false));
    }

    // ---------- Usuario ----------
    @Test void contrasenaCorta() { assertThrows(ReglaNegocioException.class, () -> Usuario.validarContrasena("123")); }
    @Test void contrasenaValida() { assertDoesNotThrow(() -> Usuario.validarContrasena("admin123")); }
    @Test void cuentaEmpleadoSinEmpleado() { assertThrows(ReglaNegocioException.class, () -> Usuario.validarRolEmpleado(Rol.EMPLEADO, null)); }
    @Test void ultimoAdminNoPierdeRol() {
        Usuario admin = Usuario.nuevo("admin", "x", Rol.ADMIN);
        assertThrows(ReglaNegocioException.class, () -> admin.validarCambioDeRolOEstado(true, Rol.GESTOR, true));
        assertThrows(ReglaNegocioException.class, () -> admin.validarEliminacion(true, false));
    }

    // ---------- Mantenimiento ----------
    private Activo activo() {
        Categoria c = categoria(5, "20", 1);
        c.setId(1L);
        Activo a = Activo.nuevo("ACT-0001", "Laptop", "Dell", "X", "SN1", BigDecimal.TEN, "USD", LocalDate.now(), null, c);
        a.setId(1L);
        return a;
    }

    @Test void mantenimientoSigueElFlujoDeEstados() {
        Mantenimiento m = Mantenimiento.reportar(activo(), empleado("1710034065", true, 1L), TipoMantenimiento.CORRECTIVO, "No enciende");
        assertThrows(ReglaNegocioException.class, () -> m.cambiarEstado(EstadoMantenimiento.RESUELTO, null));
        m.cambiarEstado(EstadoMantenimiento.EN_PROCESO, null);
        m.cambiarEstado(EstadoMantenimiento.RESUELTO, null);
        assertNotNull(m.getFechaResolucion());
        assertThrows(ReglaNegocioException.class, () -> m.cambiarEstado(EstadoMantenimiento.EN_PROCESO, null));
    }
    @Test void mantenimientoDeActivoDadoDeBaja() {
        Activo a = activo();
        a.setEstado(EstadoActivo.DE_BAJA);
        assertThrows(ReglaNegocioException.class,
                () -> Mantenimiento.reportar(a, empleado("1710034065", true, 1L), TipoMantenimiento.CORRECTIVO, "x"));
    }
    @Test void mantenimientoDeEmpleadoInactivo() {
        assertThrows(ReglaNegocioException.class,
                () -> Mantenimiento.reportar(activo(), empleado("1710034065", false, 1L), TipoMantenimiento.CORRECTIVO, "x"));
    }
    @Test void soloElCustodioReporta() {
        assertThrows(ReglaNegocioException.class, () -> Mantenimiento.validarReportante(1L, 2L));
    }

    @Test
    void equipoAsignadoVuelveASuResponsableAlTerminarElMantenimiento() {
        Activo activo = new Activo();
        activo.setEstado(EstadoActivo.ASIGNADO);
        activo.pasarAMantenimiento();
        activo.retomarAsignacion();
        assertEquals(
                EstadoActivo.ASIGNADO, activo.getEstado());
        assertThrows(ReglaNegocioException.class, activo::retomarAsignacion);
    }

    private final LocalDate hoy = LocalDate.now();

    private Asignacion asignar(LocalDate compra, LocalDate fecha, LocalDate limite) {
        Categoria c = categoria(3, "33", 1);
        c.setId(1L);
        Activo a = Activo.nuevo("ACT-1", "Laptop", "Dell", "X", "SN1", BigDecimal.TEN, "USD", compra, null, c);
        Empleado e = new Empleado();
        e.setActivo(true);
        return Asignacion.nueva(a, e, Usuario.nuevo("g", "x", Rol.GESTOR), fecha, limite != null, limite, null);
    }

    @Test
    void rechazaFechasImposibles() {
        LocalDate compra = hoy.minusDays(10);
        assertThrows(DatoInvalidoException.class, () -> asignar(hoy.plusDays(1), hoy, null));
        assertThrows(DatoInvalidoException.class, () -> asignar(compra, compra.minusDays(1), null));
        assertThrows(DatoInvalidoException.class, () -> asignar(compra, hoy.plusDays(1), null));
        assertThrows(DatoInvalidoException.class, () -> asignar(compra, null, hoy.minusDays(1)));
        assertThrows(DatoInvalidoException.class, () -> asignar(compra, hoy.minusDays(5), hoy.minusDays(1)));
        assertDoesNotThrow(() -> asignar(compra, null, hoy));

        Asignacion asignacion = asignar(compra, hoy.minusDays(5), null);
        assertThrows(DatoInvalidoException.class, () -> asignacion.registrarDevolucion(hoy.minusDays(6), null, false));
        assertThrows(DatoInvalidoException.class, () -> asignacion.registrarDevolucion(hoy.plusDays(1), null, false));
        assertThrows(DatoInvalidoException.class, () -> asignacion.validarFechaDeCompra(compra, hoy));
        assertEquals(EstadoAsignacion.ACTIVA, asignacion.getEstadoAsignacion());
    }

    @Test
    void devolverUnEquipoEnMantenimientoManualLoDejaEnMantenimiento() {
        Asignacion asignacion = asignar(hoy, hoy, null);
        asignacion.getActivo().pasarAMantenimiento();
        asignacion.registrarDevolucion(null, null, false);
        assertEquals(EstadoActivo.EN_MANTENIMIENTO, asignacion.getActivo().getEstado());
    }

    @Test
    void reglasNuevasDeReporteContrasenaYAcceso() {
        assertThrows(ReglaNegocioException.class, () -> Mantenimiento.validarSinReporteAbierto(true));
        assertThrows(ReglaNegocioException.class, () -> Usuario.validarContrasena("x".repeat(73)));
        assertDoesNotThrow(() -> Usuario.validarContrasena("x".repeat(72)));
        assertThrows(ReglaNegocioException.class, () -> categoria(3, "0", 1).validar());

        Usuario admin = Usuario.nuevo("a", "x", Rol.ADMIN);
        Empleado empleado = new Empleado();
        admin.setEmpleado(empleado);
        assertFalse(admin.puedeIngresar());
        empleado.setActivo(true);
        assertTrue(admin.puedeIngresar());
        assertThrows(ReglaNegocioException.class, () -> empleado.validarDesactivacion(new Empleado(), true));
        assertDoesNotThrow(() -> empleado.validarDesactivacion(new Empleado(), false));
    }
}
