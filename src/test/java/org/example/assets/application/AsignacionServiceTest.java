package org.example.assets.application;

import org.example.assets.application.ports.out.*;
import org.example.assets.application.services.AsignacionService;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.math.BigDecimal;
import java.time.LocalDate;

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
    private NotificacionPort notificaciones;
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
        notificaciones = mock(NotificacionPort.class);
        when(notificaciones.enviarNotificacionAsignacion(any())).thenReturn(Mono.empty());
        when(notificaciones.enviarNotificacionDevolucion(any())).thenReturn(Mono.empty());
        when(departamentos.guardar(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        service = new AsignacionService(asignaciones, activos, empleados, usuarios, mantenimientos, notificaciones, departamentos);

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

        when(activos.buscarPorIdConBloqueo(1L)).thenReturn(Mono.just(activo));
        when(asignaciones.buscarActivaPorActivoId(1L)).thenReturn(Mono.empty());
        when(empleados.buscarPorId(2L)).thenReturn(Mono.just(empleado));
        when(usuarios.buscarPorId(3L)).thenReturn(Mono.just(gestor));
        when(mantenimientos.existeNoResueltoPorActivo(1L)).thenReturn(Mono.just(false));
        when(activos.guardar(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(asignaciones.guardar(any())).thenAnswer(invocation -> Mono.just(invocation.getArgument(0)));
        when(departamentos.buscarPorIdConBloqueo(5L)).thenReturn(Mono.just(departamento));
        when(asignaciones.sumarCostoActivasPorDepartamento(5L)).thenReturn(Mono.just(BigDecimal.ZERO));
    }

    private Mono<Asignacion> asignar() {
        return service.asignar(1L, 2L, 3L, LocalDate.now(), false, null, null);
    }

    @Test
    void assignsAvailableAssetAndRecordsAuthenticatedManager() {
        StepVerifier.create(asignar())
                .assertNext(result -> {
                    assertEquals(EstadoAsignacion.ACTIVA, result.getEstadoAsignacion());
                    assertEquals(EstadoActivo.ASIGNADO, activo.getEstado());
                    assertEquals(gestor, result.getGestor());
                    assertEquals(empleado, result.getEmpleado());
                })
                .verifyComplete();
        verify(asignaciones).guardar(any(Asignacion.class));
    }

    @Test
    void rejectsAssignmentWhenAssetAlreadyHasActiveAssignment() {
        when(asignaciones.buscarActivaPorActivoId(1L)).thenReturn(Mono.just(new Asignacion()));

        StepVerifier.create(asignar()).verifyError(ReglaNegocioException.class);
        verify(asignaciones, never()).guardar(any());
    }

    @Test
    void rejectsAssignmentWhenDepartmentBudgetIsExhausted() {
        when(asignaciones.sumarCostoActivasPorDepartamento(5L)).thenReturn(Mono.just(new BigDecimal("95.00")));

        StepVerifier.create(asignar())
                .expectErrorSatisfies(ex -> {
                    assertInstanceOf(ReglaNegocioException.class, ex);
                    assertTrue(ex.getMessage().contains("presupuesto"));
                    assertTrue(ex.getMessage().contains("5.00"));
                })
                .verify();
        verify(asignaciones, never()).guardar(any());
    }

    @Test
    void allowsAssignmentThatUsesExactlyTheRemainingBudgetAndUpdatesConsumption() {
        when(asignaciones.sumarCostoActivasPorDepartamento(5L))
                .thenReturn(Mono.just(new BigDecimal("90.00")), Mono.just(new BigDecimal("100.00")));

        StepVerifier.create(asignar()).expectNextCount(1).verifyComplete();

        assertEquals(new BigDecimal("100.00"), departamento.getValorActualActivos());
        verify(departamentos).guardar(departamento);
    }

    @Test
    void rejectsEmployeeAsAssignmentManager() {
        gestor.setRol(Rol.EMPLEADO);

        StepVerifier.create(asignar()).verifyError(ReglaNegocioException.class);
        verify(asignaciones, never()).guardar(any());
    }

    @Test
    void returnsAssetToInventoryAndUpdatesConsumption() {
        activo.setEstado(EstadoActivo.ASIGNADO);
        departamento.setValorActualActivos(BigDecimal.TEN);
        Asignacion activa = new Asignacion(9L, activo, empleado, gestor, LocalDate.now(), null, false, null,
                EstadoAsignacion.ACTIVA, null, null, null);
        when(asignaciones.buscarPorIdConBloqueo(9L)).thenReturn(Mono.just(activa));

        StepVerifier.create(service.devolver(9L, null, "ok"))
                .assertNext(result -> assertEquals(EstadoAsignacion.DEVUELTO, result.getEstadoAsignacion()))
                .verifyComplete();
        assertEquals(EstadoActivo.DISPONIBLE, activo.getEstado());
        assertEquals(BigDecimal.ZERO, departamento.getValorActualActivos());
        verify(notificaciones).enviarNotificacionDevolucion(any());
    }

    @Test
    void rejectsReturningAFinishedAssignment() {
        Asignacion devuelta = new Asignacion();
        devuelta.setEstadoAsignacion(EstadoAsignacion.DEVUELTO);
        when(asignaciones.buscarPorIdConBloqueo(9L)).thenReturn(Mono.just(devuelta));

        StepVerifier.create(service.devolver(9L, null, null)).verifyError(ReglaNegocioException.class);
        verify(asignaciones, never()).guardar(any());
    }
}
