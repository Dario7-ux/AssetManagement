package org.example.assets.application;

import org.example.assets.application.ports.out.*;
import org.example.assets.application.services.AsignacionService;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AsignacionServiceTest {
    private AsignacionRepositoryPort asignaciones;
    private ActivoRepositoryPort activos;
    private EmpleadoOut empleados;
    private UsuarioOut usuarios;
    private MantenimientoRepositoryPort mantenimientos;
    private DepartamentoRepositoryPort departamentos;
    private Departamento departamento;
    private AsignacionService service;
    private Activo activo;
    private Empleado empleado;
    private Usuario gestor;

    @BeforeEach
    void setUp() {
        asignaciones = mock(AsignacionRepositoryPort.class);
        activos = mock(ActivoRepositoryPort.class);
        empleados = mock(EmpleadoOut.class);
        usuarios = mock(UsuarioOut.class);
        mantenimientos = mock(MantenimientoRepositoryPort.class);
        departamentos = mock(DepartamentoRepositoryPort.class);
        service = new AsignacionService(asignaciones, activos, empleados, usuarios, mantenimientos, null, departamentos);

        Categoria categoria = Categoria.nueva("EQ", "Equipos", null, 5, BigDecimal.TEN);
        categoria.setId(1L);
        activo = Activo.nuevo("A-1", "Laptop", "Marca", "Modelo", "SN-1",
                BigDecimal.TEN, "USD", LocalDate.now(), null, categoria);
        activo.setId(1L);
        empleado = new Empleado();
        empleado.setId(2L);
        empleado.setActivo(true);
        departamento = Departamento.nuevo("DEP-0001", "Sistemas", null, null, new BigDecimal("100.00"));
        departamento.setId(5L);
        empleado.setDepartamento(departamento);
        gestor = Usuario.nuevo("gestor", "hash", Rol.GESTOR);
        gestor.setId(3L);

        when(activos.buscarPorIdConBloqueo(1L)).thenReturn(Optional.of(activo));
        when(asignaciones.buscarActivaPorActivoId(1L)).thenReturn(Optional.empty());
        when(empleados.buscarPorId(2L)).thenReturn(Optional.of(empleado));
        when(usuarios.buscarPorId(3L)).thenReturn(Optional.of(gestor));
        when(mantenimientos.existeNoResueltoPorActivo(1L)).thenReturn(false);
        when(activos.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(asignaciones.guardar(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(departamentos.buscarPorId(5L)).thenReturn(Optional.of(departamento));
        when(asignaciones.sumarCostoActivasPorDepartamento(5L)).thenReturn(BigDecimal.ZERO);
    }

    @Test
    void assignsAvailableAssetAndRecordsAuthenticatedManager() {
        Asignacion result = service.asignar(1L, 2L, 3L, LocalDate.now(),
                false, null, null);

        assertEquals(EstadoAsignacion.ACTIVA, result.getEstadoAsignacion());
        assertEquals(EstadoActivo.ASIGNADO, activo.getEstado());
        assertEquals(gestor, result.getGestor());
        assertEquals(empleado, result.getEmpleado());
        verify(asignaciones).guardar(any(Asignacion.class));
    }

    @Test
    void rejectsAssignmentWhenAssetAlreadyHasActiveAssignment() {
        when(asignaciones.buscarActivaPorActivoId(1L)).thenReturn(Optional.of(new Asignacion()));

        assertThrows(ReglaNegocioException.class, () -> service.asignar(
                1L, 2L, 3L, LocalDate.now(), false, null, null));
        verify(asignaciones, never()).guardar(any());
    }

    @Test
    void rejectsAssignmentWhenDepartmentBudgetIsExhausted() {
        when(asignaciones.sumarCostoActivasPorDepartamento(5L)).thenReturn(new BigDecimal("95.00"));

        ReglaNegocioException ex = assertThrows(ReglaNegocioException.class, () -> service.asignar(
                1L, 2L, 3L, LocalDate.now(), false, null, null));
        assertTrue(ex.getMessage().contains("presupuesto"));
        assertTrue(ex.getMessage().contains("5.00"));
        verify(asignaciones, never()).guardar(any());
    }

    @Test
    void allowsAssignmentThatUsesExactlyTheRemainingBudgetAndUpdatesConsumption() {
        when(asignaciones.sumarCostoActivasPorDepartamento(5L))
                .thenReturn(new BigDecimal("90.00"), new BigDecimal("100.00"));

        service.asignar(1L, 2L, 3L, LocalDate.now(), false, null, null);

        assertEquals(new BigDecimal("100.00"), departamento.getValorActualActivos());
        verify(departamentos).guardar(departamento);
    }

    @Test
    void rejectsEmployeeAsAssignmentManager() {
        gestor.setRol(Rol.EMPLEADO);

        assertThrows(ReglaNegocioException.class, () -> service.asignar(
                1L, 2L, 3L, LocalDate.now(), false, null, null));
        verify(asignaciones, never()).guardar(any());
    }
}
