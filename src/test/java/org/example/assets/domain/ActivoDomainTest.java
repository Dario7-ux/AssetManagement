package org.example.assets.domain;

import org.example.assets.domain.exception.ActivoNoDisponibleException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ActivoDomainTest {
    private Categoria categoria;
    private Empleado empleado;
    private Usuario gestor;

    @BeforeEach
    void setUp() {
        categoria = Categoria.nueva("COMP", "Equipos de Computo", "Laptops y computadoras",
                3, new BigDecimal("33.33"));
        categoria.setId(1L);
        empleado = new Empleado();
        empleado.setId(10L);
        empleado.setActivo(true);
        gestor = Usuario.nuevo("gestor1", "secret123", Rol.GESTOR);
        gestor.setId(20L);
    }

    private Activo nuevoActivo(String codigo) {
        return Activo.nuevo(codigo, "Laptop Dell", "Dell", "Latitude", "SN-" + codigo,
                new BigDecimal("1500.00"), "USD", LocalDate.now(),
                LocalDate.now().plusYears(3), categoria);
    }

    @Test
    @DisplayName("Debe crear un activo valido con estado inicial DISPONIBLE")
    void crearActivoDisponible() {
        Activo activo = nuevoActivo("ACT-001");
        assertEquals(EstadoActivo.DISPONIBLE, activo.getEstado());
        assertEquals(new BigDecimal("1500.00"), activo.getCostoAdquisicion());
    }

    @Test
    @DisplayName("Debe cambiar el estado a ASIGNADO al crear una asignacion")
    void asignarActivoDisponible() {
        Activo activo = nuevoActivo("ACT-002");
        Asignacion asignacion = Asignacion.nueva(activo, empleado, gestor, LocalDate.now(),
                false, null, "Equipo para analista");
        assertEquals(EstadoActivo.ASIGNADO, activo.getEstado());
        assertEquals(EstadoAsignacion.ACTIVA, asignacion.getEstadoAsignacion());
        assertEquals(empleado, asignacion.getEmpleado());
        assertEquals(gestor, asignacion.getGestor());
        assertNull(asignacion.getFechaDevolucion());
    }

    @Test
    @DisplayName("Debe rechazar la asignacion de un activo que no esta DISPONIBLE")
    void asignarActivoNoDisponible() {
        Activo activo = nuevoActivo("ACT-003");
        activo.pasarAMantenimiento();
        assertThrows(ActivoNoDisponibleException.class, () -> Asignacion.nueva(
                activo, empleado, gestor, LocalDate.now(), false, null, "Intento invalido"));
    }

    @Test
    @DisplayName("Debe finalizar la asignacion y devolver el activo a DISPONIBLE")
    void devolverActivoExitoso() {
        Activo activo = nuevoActivo("ACT-004");
        Asignacion asignacion = Asignacion.nueva(activo, empleado, gestor, LocalDate.now(),
                false, null, "Prestamo temporal");
        asignacion.registrarDevolucion(LocalDate.now(), "Devuelto en perfecto estado", false);
        assertEquals(EstadoAsignacion.DEVUELTO, asignacion.getEstadoAsignacion());
        assertEquals(EstadoActivo.DISPONIBLE, activo.getEstado());
        assertNotNull(asignacion.getFechaDevolucion());
    }

    @Test
    @DisplayName("Debe mantener el activo en mantenimiento luego de la devolucion")
    void devolverActivoConMantenimientoPendiente() {
        Activo activo = nuevoActivo("ACT-004-M");
        Asignacion asignacion = Asignacion.nueva(activo, empleado, gestor, LocalDate.now(),
                false, null, "Equipo con novedad");
        asignacion.registrarDevolucion(LocalDate.now(), "Reportado", true);
        assertEquals(EstadoActivo.EN_MANTENIMIENTO, activo.getEstado());
    }

    @Test
    @DisplayName("No debe permitir devolver dos veces una asignacion")
    void devolverAsignacionYaFinalizada() {
        Asignacion asignacion = Asignacion.nueva(nuevoActivo("ACT-005"), empleado, gestor,
                LocalDate.now(), false, null, "Accesorios");
        asignacion.registrarDevolucion(LocalDate.now(), "Primera devolucion", false);
        assertThrows(ReglaNegocioException.class,
                () -> asignacion.registrarDevolucion(LocalDate.now(), "Segunda devolucion", false));
    }

    @Test
    @DisplayName("No debe permitir reactivar un activo que fue dado de baja")
    void activoDadoDeBajaNoReactivable() {
        Activo activo = nuevoActivo("ACT-006");
        activo.darDeBaja();
        assertEquals(EstadoActivo.DE_BAJA, activo.getEstado());
        assertThrows(ReglaNegocioException.class, activo::liberarDeAsignacion);
        assertThrows(ReglaNegocioException.class, activo::pasarAMantenimiento);
    }

    @Test
    @DisplayName("Debe rechazar un fin de garantia igual o anterior a la fecha de adquisicion")
    void rechazarGarantiaAnteriorAAdquisicion() {
        LocalDate adquisicion = LocalDate.of(2026, 1, 15);
        assertThrows(org.example.assets.domain.exception.DatoInvalidoException.class, () ->
                Activo.nuevo("ACT-900", "Laptop", "Dell", "Latitude", "SN-900",
                        new BigDecimal("100"), "USD", adquisicion, adquisicion, categoria));
        assertThrows(org.example.assets.domain.exception.DatoInvalidoException.class, () ->
                Activo.nuevo("ACT-901", "Laptop", "Dell", "Latitude", "SN-901",
                        new BigDecimal("100"), "USD", adquisicion, adquisicion.minusDays(1), categoria));
        assertDoesNotThrow(() ->
                Activo.nuevo("ACT-902", "Laptop", "Dell", "Latitude", "SN-902",
                        new BigDecimal("100"), "USD", adquisicion, null, categoria));
    }
}
