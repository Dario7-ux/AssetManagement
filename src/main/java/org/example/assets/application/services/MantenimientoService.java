package org.example.assets.application.services;

import org.example.assets.application.ports.in.MantenimientoUseCase;
import org.example.assets.application.ports.out.*;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.*;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

public class MantenimientoService implements MantenimientoUseCase {
    private final MantenimientoRepositoryPort mantenimientos;
    private final ActivoRepositoryPort activos;
    private final EmpleadoOut empleados;
    private final UsuarioOut usuarios;
    private final AsignacionRepositoryPort asignaciones;

    public MantenimientoService(MantenimientoRepositoryPort mantenimientos, ActivoRepositoryPort activos,
                                EmpleadoOut empleados, UsuarioOut usuarios,
                                AsignacionRepositoryPort asignaciones) {
        this.mantenimientos = mantenimientos;
        this.activos = activos;
        this.empleados = empleados;
        this.usuarios = usuarios;
        this.asignaciones = asignaciones;
    }

    @Override
    @Transactional
    public Mantenimiento reportar(Long activoId, Long empleadoId, Long usuarioId,
                                  TipoMantenimiento tipo, String descripcion) {
        if (activoId == null || empleadoId == null) {
            throw new DatoInvalidoException("Activo y empleado reportante son obligatorios");
        }
        Activo activo = activos.buscarPorIdConBloqueo(activoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Activo no encontrado"));
        if (activo.getEstado() == EstadoActivo.DE_BAJA) {
            throw new ReglaNegocioException("No se puede reportar mantenimiento para un activo dado de baja");
        }
        Empleado empleado = empleados.buscarPorId(empleadoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Empleado no encontrado"));
        asignaciones.buscarActivaPorActivoId(activoId).ifPresent(asignacion -> {
            if (asignacion.getEmpleado() == null || !empleadoId.equals(asignacion.getEmpleado().getId())) {
                throw new ReglaNegocioException("El reporte debe pertenecer al empleado con la asignacion activa");
            }
        });
        Mantenimiento mantenimiento = Mantenimiento.reportar(activo, empleado, tipo, descripcion);
        if (usuarioId != null) {
            mantenimiento.setUsuario(usuarios.buscarPorId(usuarioId)
                    .orElseThrow(() -> new RecursoNoEncontradoException("Usuario autenticado no encontrado")));
        }
        activo.pasarAMantenimiento();
        activos.guardar(activo);
        return mantenimientos.guardar(mantenimiento);
    }

    @Override
    @Transactional
    public Mantenimiento actualizarEstado(Long id, EstadoMantenimiento nuevoEstado, Long usuarioId) {
        if (nuevoEstado == null) throw new DatoInvalidoException("El nuevo estado es obligatorio");
        Mantenimiento mantenimiento = mantenimientos.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mantenimiento no encontrado"));
        if (mantenimiento.getEstado() == EstadoMantenimiento.RESUELTO) {
            throw new ReglaNegocioException("Un mantenimiento resuelto no puede reabrirse");
        }
        if (mantenimiento.getEstado() == EstadoMantenimiento.ABIERTO
                && nuevoEstado != EstadoMantenimiento.EN_PROCESO) {
            throw new ReglaNegocioException("Un mantenimiento abierto debe pasar a EN_PROCESO");
        }
        if (mantenimiento.getEstado() == EstadoMantenimiento.EN_PROCESO
                && nuevoEstado != EstadoMantenimiento.RESUELTO) {
            throw new ReglaNegocioException("Un mantenimiento en proceso solo puede pasar a RESUELTO");
        }
        Usuario gestor = usuarios.buscarPorId(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("Usuario autenticado no encontrado"));
        mantenimiento.setUsuario(gestor);
        mantenimiento.setEstado(nuevoEstado);
        if (nuevoEstado == EstadoMantenimiento.RESUELTO) mantenimiento.setFechaResolucion(LocalDateTime.now());
        Mantenimiento actualizado = mantenimientos.guardar(mantenimiento);
        if (nuevoEstado == EstadoMantenimiento.RESUELTO
                && !mantenimientos.existeNoResueltoPorActivo(mantenimiento.getActivo().getId())) {
            Activo activo = activos.buscarPorIdConBloqueo(mantenimiento.getActivo().getId())
                    .orElseThrow(() -> new RecursoNoEncontradoException("Activo no encontrado"));
            if (activo.getEstado() != EstadoActivo.DE_BAJA) {
                boolean asignado = asignaciones.buscarActivaPorActivoId(activo.getId()).isPresent();
                if (asignado) activo.setEstado(EstadoActivo.ASIGNADO);
                else activo.liberarDeAsignacion();
                activos.guardar(activo);
            }
        }
        return actualizado;
    }

    @Override
    public Mantenimiento buscarPorId(Long id) {
        return mantenimientos.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Mantenimiento no encontrado"));
    }

    @Override
    public List<Mantenimiento> listarTodos() { return mantenimientos.listarTodos(); }

    @Override
    public List<Mantenimiento> listarPorEmpleado(Long empleadoId) {
        if (empleadoId == null) throw new DatoInvalidoException("El id del empleado es obligatorio");
        return mantenimientos.listarPorEmpleado(empleadoId);
    }
}
