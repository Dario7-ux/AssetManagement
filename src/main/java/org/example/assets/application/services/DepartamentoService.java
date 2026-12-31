package org.example.assets.application.services;

import org.example.assets.domain.exception.DepartamentoNoEncontradoException;
import org.example.assets.application.ports.in.DepartamentoUseCase;
import org.example.assets.application.ports.out.DepartamentoRepositoryPort;
import org.example.assets.application.ports.out.EmpleadoOut;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.reglas.DatoDuplicadoException;
import org.example.assets.domain.models.Departamento;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public class DepartamentoService implements DepartamentoUseCase {

    private final DepartamentoRepositoryPort departamentoRepositoryPort;
    private final EmpleadoOut empleadoOut;

    public DepartamentoService(DepartamentoRepositoryPort departamentoRepositoryPort, EmpleadoOut empleadoOut) {
        this.departamentoRepositoryPort = departamentoRepositoryPort;
        this.empleadoOut = empleadoOut;
    }

    @Override
    public Mono<Departamento> registrar(Departamento departamento) {
        return Mono.defer(() -> {
            validar(departamento);
            return validarUnicos(departamento, null,
                    "Ya existe un departamento con el código '" + departamento.getCodigo() + "'",
                    "Ya existe un departamento con el nombre '" + departamento.getNombre() + "'")
                    .then(Mono.defer(() -> departamentoRepositoryPort.guardar(departamento)));
        });
    }

    @Override
    @Transactional
    public Mono<Departamento> actualizar(Long id, Departamento departamento) {
        return departamentoRepositoryPort.buscarPorIdConBloqueo(id)
                .switchIfEmpty(noEncontrado(id))
                .flatMap(anterior -> {
            validar(departamento);
            return validarUnicos(departamento, id,
                    "El código del departamento ya está en uso",
                    "El nombre del departamento ya está en uso")
                    .then(Mono.defer(() -> guardarCambios(anterior, departamento)));
        });
    }

    private Mono<Departamento> guardarCambios(Departamento anterior, Departamento departamento) {
        departamento.setId(anterior.getId());
        if (departamento.getPresupuestoMaximo() == null
                || departamento.getPresupuestoMaximo().compareTo(BigDecimal.ZERO) <= 0) {
            departamento.setPresupuestoMaximo(anterior.getPresupuestoMaximo());
        }
        anterior.validarNuevoPresupuesto(departamento.getPresupuestoMaximo());
        departamento.setValorActualActivos(anterior.getValorActualActivos());
        departamento.setCreado(anterior.getCreado());
        return departamentoRepositoryPort.guardar(departamento);
    }

    private void validar(Departamento departamento) {
        if (departamento == null) throw new DatoInvalidoException("El departamento es obligatorio");
        departamento.validar();
        departamento.setCodigo(departamento.getCodigo().trim());
        departamento.setNombre(departamento.getNombre().trim());
    }

    private Mono<Void> validarUnicos(Departamento departamento, Long id, String codigoRepetido, String nombreRepetido) {
        return rechazarSiEsOtro(departamentoRepositoryPort.buscarPorCodigo(departamento.getCodigo().trim()),
                id, codigoRepetido)
                .then(Mono.defer(() -> rechazarSiEsOtro(
                        departamentoRepositoryPort.buscarPorNombre(departamento.getNombre().trim()),
                        id, nombreRepetido)));
    }

    private Mono<Void> rechazarSiEsOtro(Mono<Departamento> busqueda, Long id, String mensaje) {
        return busqueda.filter(d -> !d.getId().equals(id))
                .flatMap(d -> Mono.error(new DatoDuplicadoException(mensaje)));
    }

    @Override
    @Transactional
    public Mono<Void> eliminar(Long id) {
        return buscarPorId(id)
                .flatMap(departamento -> empleadoOut.existePorDepartamento(id)
                        .doOnNext(departamento::validarEliminacion))
                .then(Mono.defer(() -> departamentoRepositoryPort.eliminar(id)));
    }

    @Override
    public Mono<Departamento> buscarPorId(Long id) {
        if (id == null) {
            return Mono.error(new DatoInvalidoException("El id del departamento es obligatorio"));
        }
        return departamentoRepositoryPort.buscarPorId(id)
                .switchIfEmpty(noEncontrado(id));
    }

    private static Mono<Departamento> noEncontrado(Long id) {
        return Mono.error(() -> new DepartamentoNoEncontradoException("Departamento con id " + id + " no encontrado"));
    }

    @Override
    public Flux<Departamento> listarTodos() {
        return departamentoRepositoryPort.listarTodos();
    }
}
