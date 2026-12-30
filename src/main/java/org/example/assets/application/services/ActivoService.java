package org.example.assets.application.services;

import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.application.ports.in.RegistrarActivoUseCase;
import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.application.ports.out.AsignacionRepositoryPort;
import org.example.assets.application.ports.out.CategoriaRepositoryPort;
import org.example.assets.application.ports.out.MantenimientoRepositoryPort;
import org.example.assets.application.ports.out.TipoCambioPort;
import org.example.assets.domain.exception.CategoriaNoEncontradaException;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Categoria;
import org.example.assets.domain.models.EstadoActivo;
import org.example.assets.domain.models.EstadoAsignacion;
import org.springframework.transaction.annotation.Transactional;

import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ActivoService implements RegistrarActivoUseCase, GestionarActivoUseCase {

    private static final String MONEDA_BASE = "USD";

    private final ActivoRepositoryPort activoRepositoryPort;
    private final AsignacionRepositoryPort asignacionRepositoryPort;
    private final MantenimientoRepositoryPort mantenimientoRepositoryPort;
    private final CategoriaRepositoryPort categoriaRepositoryPort;
    private final TipoCambioPort tipoCambioPort;
    private final Scheduler hilosBloqueantes;

    public ActivoService(
            ActivoRepositoryPort activoRepositoryPort,
            AsignacionRepositoryPort asignacionRepositoryPort,
            MantenimientoRepositoryPort mantenimientoRepositoryPort,
            CategoriaRepositoryPort categoriaRepositoryPort,
            TipoCambioPort tipoCambioPort,
            Scheduler hilosBloqueantes) {
        this.activoRepositoryPort = activoRepositoryPort;
        this.asignacionRepositoryPort = asignacionRepositoryPort;
        this.mantenimientoRepositoryPort = mantenimientoRepositoryPort;
        this.categoriaRepositoryPort = categoriaRepositoryPort;
        this.tipoCambioPort = tipoCambioPort;
        this.hilosBloqueantes = hilosBloqueantes;
    }

    @Override
    public Mono<Activo> registrar(
            String codigoInventario,
            String nombre,
            String marca,
            String modelo,
            String numeroSerie,
            BigDecimal costo,
            String moneda,
            LocalDate fechaAdquisicion,
            LocalDate finGarantia,
            Long categoriaId) {

        return Mono.fromCallable(() -> buscarCategoria(categoriaId))
                .subscribeOn(hilosBloqueantes)
                .flatMap(categoria -> costoEnDolares(costo, moneda)
                        .publishOn(hilosBloqueantes)
                        .map(costoBase -> registrar(Activo.nuevo(
                                codigoInventario,
                                nombre,
                                marca,
                                modelo,
                                numeroSerie,
                                costoBase,
                                MONEDA_BASE,
                                fechaAdquisicion,
                                finGarantia,
                                categoria))));
    }

    private Categoria buscarCategoria(Long categoriaId) {
        return categoriaRepositoryPort.buscarPorId(categoriaId)
                .orElseThrow(() -> new CategoriaNoEncontradaException("Categoría con id " + categoriaId + " no encontrada"));
    }

    /** Todos los costos se guardan en dólares: convierte solo si la moneda es extranjera. */
    private Mono<BigDecimal> costoEnDolares(BigDecimal costo, String moneda) {
        if (costo == null) {
            return Mono.error(new DatoInvalidoException("El costo de adquisición debe ser mayor a cero"));
        }
        String origen = normalizarMoneda(moneda);
        return MONEDA_BASE.equals(origen)
                ? Mono.just(costo)
                : tipoCambioPort.convertir(costo, origen, MONEDA_BASE);
    }

    private static String normalizarMoneda(String moneda) {
        return moneda != null && !moneda.isBlank() ? moneda.trim().toUpperCase() : MONEDA_BASE;
    }

    @Override
    public Activo registrar(Activo activo) {
        if (activo == null) {
            throw new DatoInvalidoException("El activo no puede ser nulo");
        }

        // Validar unicidad de codigo de inventario y numero de serie
        if (activoRepositoryPort.buscarPorCodigoInventario(activo.getCodigoInventario()).isPresent()) {
            throw new ReglaNegocioException("Ya existe un activo registrado con el código de inventario '" + activo.getCodigoInventario() + "'");
        }
        if (activoRepositoryPort.buscarPorNumeroSerie(activo.getNumeroSerie()).isPresent()) {
            throw new ReglaNegocioException("Ya existe un activo registrado con el número de serie '" + activo.getNumeroSerie() + "'");
        }

        Long catId = activo.getCategoria().getId();
        Categoria categoria = categoriaRepositoryPort.buscarPorId(catId)
                .orElseThrow(() -> new CategoriaNoEncontradaException("Categoría con id " + catId + " no encontrada"));

        activo.setCategoria(categoria);
        return activoRepositoryPort.guardar(activo);
    }

    @Override
    public Activo buscarPorId(Long id) {
        if (id == null) {
            throw new DatoInvalidoException("El id del activo es obligatorio");
        }
        return activoRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Activo con id " + id + " no encontrado"));
    }

    @Override
    public Mono<Activo> actualizar(Long id, Activo cambios) {
        return Mono.fromCallable(() -> buscarPorId(id))
                .subscribeOn(hilosBloqueantes)
                .flatMap(existente -> costoActualizado(existente, cambios))
                .publishOn(hilosBloqueantes)
                .map(costo -> guardarCambios(id, cambios, costo));
    }

    /**
     * Si costo y moneda no cambiaron, el costo guardado ya está en dólares y no se vuelve a convertir
     * (hay activos antiguos con el costo en USD y otra moneda registrada).
     */
    private Mono<BigDecimal> costoActualizado(Activo existente, Activo cambios) {
        boolean sinCambios = cambios != null && cambios.getCostoAdquisicion() != null
                && cambios.getCostoAdquisicion().compareTo(existente.getCostoAdquisicion()) == 0
                && normalizarMoneda(cambios.getMoneda()).equals(normalizarMoneda(existente.getMoneda()));
        if (sinCambios) {
            return Mono.just(existente.getCostoAdquisicion());
        }
        return cambios == null
                ? Mono.error(new DatoInvalidoException("Los datos del activo y su categoría son obligatorios"))
                : costoEnDolares(cambios.getCostoAdquisicion(), cambios.getMoneda());
    }

    private Activo guardarCambios(Long id, Activo cambios, BigDecimal costo) {
        Activo existente = buscarPorId(id);
        if (cambios.getCategoria() == null || cambios.getCategoria().getId() == null) {
            throw new DatoInvalidoException("Los datos del activo y su categoría son obligatorios");
        }
        if (activoRepositoryPort.buscarPorCodigoInventario(cambios.getCodigoInventario())
                .filter(a -> !a.getId().equals(id)).isPresent()) {
            throw new ReglaNegocioException("El código de inventario ya está en uso");
        }
        if (activoRepositoryPort.buscarPorNumeroSerie(cambios.getNumeroSerie())
                .filter(a -> !a.getId().equals(id)).isPresent()) {
            throw new ReglaNegocioException("El número de serie ya está en uso");
        }
        Categoria categoria = categoriaRepositoryPort.buscarPorId(cambios.getCategoria().getId())
                .orElseThrow(() -> new CategoriaNoEncontradaException("Categoría no encontrada"));
        Activo actualizado = Activo.nuevo(cambios.getCodigoInventario(), cambios.getNombre(),
                cambios.getMarca(), cambios.getModelo(), cambios.getNumeroSerie(),
                costo, MONEDA_BASE, cambios.getFechaAdquisicion(),
                cambios.getFinGarantia(), categoria);
        actualizado.setId(id);
        actualizado.setEstado(existente.getEstado());
        actualizado.setCreado(existente.getCreado());
        return activoRepositoryPort.guardar(actualizado);
    }

    @Override
    public List<Activo> listarTodos() {
        return activoRepositoryPort.listarTodos();
    }

    @Override
    public List<Activo> listarAsignadosAEmpleado(Long empleadoId) {
        if (empleadoId == null) throw new DatoInvalidoException("El empleado autenticado no tiene empleado asociado");
        return asignacionRepositoryPort.listarPorEmpleadoId(empleadoId).stream()
                .filter(asignacion -> asignacion.getEstadoAsignacion() == EstadoAsignacion.ACTIVA)
                .map(org.example.assets.domain.models.Asignacion::getActivo)
                .toList();
    }

    @Override
    public boolean estaAsignadoAEmpleado(Long activoId, Long empleadoId) {
        return asignacionRepositoryPort.listarPorEmpleadoId(empleadoId).stream()
                .anyMatch(asignacion -> asignacion.getEstadoAsignacion() == EstadoAsignacion.ACTIVA
                        && asignacion.getActivo() != null
                        && activoId.equals(asignacion.getActivo().getId()));
    }

    @Override
    public List<Activo> listarPorEstado(EstadoActivo estado) {
        if (estado == null) {
            return listarTodos();
        }
        return activoRepositoryPort.listarPorEstado(estado);
    }

    @Override
    public Activo cambiarEstado(Long activoId, EstadoActivo nuevoEstado) {
        if (nuevoEstado == null) {
            throw new DatoInvalidoException("El nuevo estado es obligatorio");
        }
        Activo activo = buscarPorId(activoId);
        boolean asignacionActiva = asignacionRepositoryPort.buscarActivaPorActivoId(activoId).isPresent();
        boolean mantenimientoPendiente = mantenimientoRepositoryPort.existeNoResueltoPorActivo(activoId);
        if (nuevoEstado == EstadoActivo.ASIGNADO && !asignacionActiva) {
            throw new ReglaNegocioException("Un activo solo puede quedar asignado mediante una asignación activa");
        }
        if (asignacionActiva && nuevoEstado != EstadoActivo.ASIGNADO
                && nuevoEstado != EstadoActivo.EN_MANTENIMIENTO) {
            throw new ReglaNegocioException("No se puede liberar un activo que mantiene una asignación activa");
        }
        if (mantenimientoPendiente && (nuevoEstado == EstadoActivo.DISPONIBLE
                || nuevoEstado == EstadoActivo.ASIGNADO)) {
            throw new ReglaNegocioException("No se puede habilitar un activo con mantenimiento pendiente");
        }

        switch (nuevoEstado) {
            case DISPONIBLE -> activo.liberarDeAsignacion();
            case EN_MANTENIMIENTO -> activo.pasarAMantenimiento();
            case DE_BAJA -> activo.darDeBaja();
            case ASIGNADO -> activo.marcarComoAsignado();
        }

        return activoRepositoryPort.guardar(activo);
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        buscarPorId(id);
        if (asignacionRepositoryPort.existePorActivo(id) || mantenimientoRepositoryPort.existePorActivo(id)) {
            throw new ReglaNegocioException("No se puede eliminar un activo con asignaciones o mantenimientos históricos");
        }
        activoRepositoryPort.eliminar(id);
    }
}
