package org.example.assets.application.services;

import java.util.Optional;
import org.example.assets.domain.models.Departamento;
import org.example.assets.application.ports.out.DepartamentoRepositoryPort;
import org.example.assets.domain.exception.ActivoNoEncontradoException;
import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.application.ports.in.RegistrarActivoUseCase;
import org.example.assets.application.ports.out.ActivoRepositoryPort;
import org.example.assets.application.ports.out.AsignacionRepositoryPort;
import org.example.assets.application.ports.out.CategoriaRepositoryPort;
import org.example.assets.application.ports.out.MantenimientoRepositoryPort;
import org.example.assets.application.ports.out.TipoCambioPort;
import org.example.assets.domain.exception.CategoriaNoEncontradaException;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.ActivoConAsignacionActivaException;
import org.example.assets.domain.exception.reglas.ActivoConHistorialException;
import org.example.assets.domain.exception.reglas.ActivoConMantenimientoPendienteException;
import org.example.assets.domain.exception.reglas.AsignacionRequeridaException;
import org.example.assets.domain.exception.reglas.BajaConReportePendienteException;
import org.example.assets.domain.exception.reglas.CostoInvalidoException;
import org.example.assets.domain.exception.reglas.DatoDuplicadoException;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Asignacion;
import org.example.assets.domain.models.Categoria;
import org.example.assets.domain.models.EstadoActivo;
import org.example.assets.domain.models.EstadoAsignacion;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ActivoService implements RegistrarActivoUseCase, GestionarActivoUseCase {

    private static final String MONEDA_BASE = "USD";

    private final ActivoRepositoryPort activoRepositoryPort;
    private final AsignacionRepositoryPort asignacionRepositoryPort;
    private final MantenimientoRepositoryPort mantenimientoRepositoryPort;
    private final CategoriaRepositoryPort categoriaRepositoryPort;
    private final TipoCambioPort tipoCambioPort;
    private final DepartamentoRepositoryPort departamentoRepositoryPort;

    public ActivoService(
            ActivoRepositoryPort activoRepositoryPort,
            AsignacionRepositoryPort asignacionRepositoryPort,
            MantenimientoRepositoryPort mantenimientoRepositoryPort,
            CategoriaRepositoryPort categoriaRepositoryPort,
            TipoCambioPort tipoCambioPort,
            DepartamentoRepositoryPort departamentoRepositoryPort) {
        this.activoRepositoryPort = activoRepositoryPort;
        this.asignacionRepositoryPort = asignacionRepositoryPort;
        this.mantenimientoRepositoryPort = mantenimientoRepositoryPort;
        this.categoriaRepositoryPort = categoriaRepositoryPort;
        this.tipoCambioPort = tipoCambioPort;
        this.departamentoRepositoryPort = departamentoRepositoryPort;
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

        return buscarCategoria(categoriaId)
                .flatMap(categoria -> costoEnDolares(costo, moneda)
                        .map(costoBase -> Activo.nuevo(
                                codigoInventario,
                                nombre,
                                marca,
                                modelo,
                                numeroSerie,
                                costoBase,
                                MONEDA_BASE,
                                fechaAdquisicion,
                                finGarantia,
                                categoria)))
                .flatMap(this::registrar);
    }

    @Override
    public Mono<Activo> registrar(Activo activo) {
        if (activo == null) {
            return Mono.error(new DatoInvalidoException("El activo no puede ser nulo"));
        }
        return validarUnicos(activo, null,
                "Ya existe un activo registrado con el código de inventario '" + activo.getCodigoInventario() + "'",
                "Ya existe un activo registrado con el número de serie '" + activo.getNumeroSerie() + "'")
                .then(Mono.defer(() -> buscarCategoria(activo.getCategoria().getId())))
                .flatMap(categoria -> {
                    activo.setCategoria(categoria);
                    return activoRepositoryPort.guardar(activo);
                });
    }

    private Mono<Categoria> buscarCategoria(Long categoriaId) {
        return categoriaRepositoryPort.buscarPorId(categoriaId)
                .switchIfEmpty(Mono.error(() ->
                        new CategoriaNoEncontradaException("Categoría con id " + categoriaId + " no encontrada")));
    }

    private Mono<Void> validarUnicos(Activo activo, Long id, String codigoRepetido, String serieRepetida) {
        return rechazarSiEsOtro(activoRepositoryPort.buscarPorCodigoInventario(sinEspacios(activo.getCodigoInventario())),
                id, codigoRepetido)
                .then(Mono.defer(() -> rechazarSiEsOtro(
                        activoRepositoryPort.buscarPorNumeroSerie(sinEspacios(activo.getNumeroSerie())), id, serieRepetida)));
    }

    private static String sinEspacios(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private Mono<Void> rechazarSiEsOtro(Mono<Activo> busqueda, Long id, String mensaje) {
        return busqueda.filter(a -> !a.getId().equals(id))
                .flatMap(a -> Mono.error(new DatoDuplicadoException(mensaje)));
    }

    /** Todos los costos se guardan en dólares: convierte solo si la moneda es extranjera. */
    private Mono<BigDecimal> costoEnDolares(BigDecimal costo, String moneda) {
        if (costo == null) {
            return Mono.error(new CostoInvalidoException("El costo de adquisición debe ser mayor a cero"));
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
    public Mono<Activo> buscarPorId(Long id) {
        if (id == null) {
            return Mono.error(new DatoInvalidoException("El id del activo es obligatorio"));
        }
        return activoRepositoryPort.buscarPorId(id)
                .switchIfEmpty(noEncontrado(id));
    }

    /** Lee el activo y lo bloquea hasta el fin de la transacción. */
    private Mono<Activo> bloquear(Long id) {
        return activoRepositoryPort.buscarPorIdConBloqueo(id).switchIfEmpty(noEncontrado(id));
    }

    private static Mono<Activo> noEncontrado(Long id) {
        return Mono.error(() -> new ActivoNoEncontradoException("Activo con id " + id + " no encontrado"));
    }

    @Override
    @Transactional
    public Mono<Activo> actualizar(Long id, Activo cambios) {
        return buscarPorId(id)
                .flatMap(existente -> costoActualizado(existente, cambios))
                .flatMap(costo -> guardarCambios(id, cambios, costo));
    }

    /**
     * Si costo y moneda no cambiaron, el costo guardado ya está en dólares y no se vuelve a convertir
     * (hay activos antiguos con el costo en USD y otra moneda registrada).
     */
    private Mono<BigDecimal> costoActualizado(Activo existente, Activo cambios) {
        if (cambios == null || cambios.getCategoria() == null || cambios.getCategoria().getId() == null) {
            return Mono.error(new DatoInvalidoException("Los datos del activo y su categoría son obligatorios"));
        }
        boolean sinCambios = cambios.getCostoAdquisicion() != null
                && cambios.getCostoAdquisicion().compareTo(existente.getCostoAdquisicion()) == 0
                && normalizarMoneda(cambios.getMoneda()).equals(normalizarMoneda(existente.getMoneda()));
        return sinCambios
                ? Mono.just(existente.getCostoAdquisicion())
                : costoEnDolares(cambios.getCostoAdquisicion(), cambios.getMoneda());
    }

    /** Vuelve a leer el activo porque su estado pudo cambiar mientras se consultaba el tipo de cambio. */
    private Mono<Activo> guardarCambios(Long id, Activo cambios, BigDecimal costo) {
        return validarUnicos(cambios, id,
                "El código de inventario ya está en uso", "El número de serie ya está en uso")
                .then(Mono.defer(() -> categoriaRepositoryPort.buscarPorId(cambios.getCategoria().getId())))
                .switchIfEmpty(Mono.error(() -> new CategoriaNoEncontradaException("Categoría no encontrada")))
                .flatMap(categoria -> bloquear(id).flatMap(existente -> {
                    Activo actualizado = Activo.nuevo(cambios.getCodigoInventario(), cambios.getNombre(),
                            cambios.getMarca(), cambios.getModelo(), cambios.getNumeroSerie(),
                            costo, MONEDA_BASE, cambios.getFechaAdquisicion(),
                            cambios.getFinGarantia(), categoria);
                    actualizado.setId(id);
                    actualizado.setEstado(existente.getEstado());
                    actualizado.setCreado(existente.getCreado());
                    return asignacionRepositoryPort.buscarActivaPorActivoId(id)
                            .map(Optional::of)
                            .defaultIfEmpty(Optional.empty())
                            .flatMap(asignacion -> asignacion.isPresent()
                                    ? guardarAsignado(existente, actualizado, asignacion.get())
                                    : activoRepositoryPort.guardar(actualizado));
                }));
    }

    /** Si el activo está asignado y cambia de costo, se revisa y actualiza el presupuesto del departamento. */
    private Mono<Activo> guardarAsignado(Activo existente, Activo actualizado, Asignacion asignacion) {
        asignacion.validarFechaDeCompra(existente.getFechaAdquisicion(), actualizado.getFechaAdquisicion());
        BigDecimal anterior = existente.getCostoAdquisicion();
        BigDecimal nuevo = actualizado.getCostoAdquisicion();
        if (asignacion.getEmpleado() == null || nuevo.compareTo(anterior) == 0) {
            return activoRepositoryPort.guardar(actualizado);
        }
        return Mono.justOrEmpty(asignacion.getEmpleado().getDepartamentoId())
                .flatMap(departamentoRepositoryPort::buscarPorIdConBloqueo)
                .flatMap(departamento -> consumoDe(departamento)
                        .doOnNext(consumo -> {
                            if (nuevo.compareTo(anterior) > 0) {
                                departamento.validarPresupuestoDisponible(consumo.subtract(anterior), nuevo);
                            }
                        })
                        .then(Mono.defer(() -> activoRepositoryPort.guardar(actualizado)))
                        .flatMap(guardado -> consumoDe(departamento)
                                .flatMap(consumo -> {
                                    departamento.setValorActualActivos(consumo);
                                    return departamentoRepositoryPort.guardar(departamento);
                                })
                                .thenReturn(guardado)))
                .switchIfEmpty(Mono.defer(() -> activoRepositoryPort.guardar(actualizado)));
    }

    private Mono<BigDecimal> consumoDe(Departamento departamento) {
        return asignacionRepositoryPort.sumarCostoActivasPorDepartamento(departamento.getId());
    }

    @Override
    public Flux<Activo> listarTodos() {
        return activoRepositoryPort.listarTodos();
    }

    @Override
    public Flux<Activo> listarAsignadosAEmpleado(Long empleadoId) {
        if (empleadoId == null) {
            return Flux.error(new DatoInvalidoException("El empleado autenticado no tiene empleado asociado"));
        }
        return asignacionRepositoryPort.listarPorEmpleadoId(empleadoId)
                .filter(asignacion -> asignacion.getEstadoAsignacion() == EstadoAsignacion.ACTIVA)
                .map(Asignacion::getActivo);
    }

    @Override
    public Mono<Boolean> estaAsignadoAEmpleado(Long activoId, Long empleadoId) {
        return asignacionRepositoryPort.listarPorEmpleadoId(empleadoId)
                .any(asignacion -> asignacion.getEstadoAsignacion() == EstadoAsignacion.ACTIVA
                        && asignacion.getActivo() != null
                        && activoId.equals(asignacion.getActivo().getId()));
    }

    @Override
    public Flux<Activo> listarPorEstado(EstadoActivo estado) {
        return estado == null ? listarTodos() : activoRepositoryPort.listarPorEstado(estado);
    }

    @Override
    @Transactional
    public Mono<Activo> cambiarEstado(Long activoId, EstadoActivo nuevoEstado) {
        if (nuevoEstado == null) {
            return Mono.error(new DatoInvalidoException("El nuevo estado es obligatorio"));
        }
        if (activoId == null) {
            return Mono.error(new DatoInvalidoException("El id del activo es obligatorio"));
        }
        return bloquear(activoId)
                .flatMap(activo -> asignacionRepositoryPort.buscarActivaPorActivoId(activoId).hasElement()
                        .flatMap(asignacionActiva -> mantenimientoRepositoryPort.existeNoResueltoPorActivo(activoId)
                                .flatMap(mantenimientoPendiente -> {
                                    aplicarEstado(activo, nuevoEstado, asignacionActiva, mantenimientoPendiente);
                                    return activoRepositoryPort.guardar(activo);
                                })));
    }

    private void aplicarEstado(Activo activo, EstadoActivo nuevoEstado,
                               boolean asignacionActiva, boolean mantenimientoPendiente) {
        if (nuevoEstado == EstadoActivo.ASIGNADO && !asignacionActiva) {
            throw new AsignacionRequeridaException("Un activo solo puede quedar asignado mediante una asignación activa");
        }
        if (asignacionActiva && nuevoEstado != EstadoActivo.ASIGNADO
                && nuevoEstado != EstadoActivo.EN_MANTENIMIENTO) {
            throw new ActivoConAsignacionActivaException("No se puede liberar un activo que mantiene una asignación activa");
        }
        if (mantenimientoPendiente && (nuevoEstado == EstadoActivo.DISPONIBLE
                || nuevoEstado == EstadoActivo.ASIGNADO)) {
            throw new ActivoConMantenimientoPendienteException("No se puede habilitar un activo con mantenimiento pendiente");
        }
        if (mantenimientoPendiente && nuevoEstado == EstadoActivo.DE_BAJA) {
            throw new BajaConReportePendienteException("Resuelve primero el reporte de mantenimiento pendiente del activo");
        }
        switch (nuevoEstado) {
            case DISPONIBLE -> activo.liberarDeAsignacion();
            case EN_MANTENIMIENTO -> activo.pasarAMantenimiento();
            case DE_BAJA -> activo.darDeBaja();
            case ASIGNADO -> activo.retomarAsignacion();
        }
    }

    @Override
    @Transactional
    public Mono<Void> eliminar(Long id) {
        return buscarPorId(id)
                .flatMap(activo -> tieneHistorial(id))
                .filter(tieneHistorial -> !tieneHistorial)
                .switchIfEmpty(Mono.error(() -> new ActivoConHistorialException(
                        "No se puede eliminar un activo con asignaciones o mantenimientos históricos")))
                .flatMap(sinHistorial -> activoRepositoryPort.eliminar(id));
    }

    private Mono<Boolean> tieneHistorial(Long id) {
        return asignacionRepositoryPort.existePorActivo(id)
                .flatMap(asignado -> asignado ? Mono.just(true) : mantenimientoRepositoryPort.existePorActivo(id));
    }
}
