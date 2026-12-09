package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Asignacion;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface AsignacionRepositoryPort {

    Asignacion guardar(Asignacion asignacion);

    Optional<Asignacion> buscarPorId(Long id);

    Optional<Asignacion> buscarPorIdConBloqueo(Long id);

    Optional<Asignacion> buscarActivaPorActivoId(Long activoId);

    boolean existePorActivo(Long activoId);

    boolean existePorGestor(Long gestorId);

    List<Asignacion> listarTodas();

    List<Asignacion> listarPorActivoId(Long activoId);

    List<Asignacion> listarPorEmpleadoId(Long empleadoId);

    /** Suma el costo de los activos con asignacion ACTIVA a empleados del departamento. */
    BigDecimal sumarCostoActivasPorDepartamento(Long departamentoId);
}
