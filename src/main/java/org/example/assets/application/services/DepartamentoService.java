package org.example.assets.application.services;

import org.example.assets.application.ports.in.DepartamentoUseCase;
import org.example.assets.application.ports.out.DepartamentoRepositoryPort;
import org.example.assets.application.ports.out.EmpleadoOut;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.domain.models.Departamento;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public class DepartamentoService implements DepartamentoUseCase {

    private final DepartamentoRepositoryPort departamentoRepositoryPort;
    private final EmpleadoOut empleadoOut;

    public DepartamentoService(DepartamentoRepositoryPort departamentoRepositoryPort, EmpleadoOut empleadoOut) {
        this.departamentoRepositoryPort = departamentoRepositoryPort;
        this.empleadoOut = empleadoOut;
    }

    @Override
    public Departamento registrar(Departamento departamento) {
        if (departamento == null) {
            throw new DatoInvalidoException("El departamento es obligatorio");
        }
        departamento.validar();

        departamentoRepositoryPort.buscarPorCodigo(departamento.getCodigo().trim()).ifPresent(d -> {
            throw new ReglaNegocioException("Ya existe un departamento con el código '" + departamento.getCodigo() + "'");
        });
        departamentoRepositoryPort.buscarPorNombre(departamento.getNombre().trim()).ifPresent(d -> {
            throw new ReglaNegocioException("Ya existe un departamento con el nombre '" + departamento.getNombre() + "'");
        });

        return departamentoRepositoryPort.guardar(departamento);
    }

    @Override
    public Departamento actualizar(Long id, Departamento departamento) {
        Departamento anterior = buscarPorId(id);
        validarNombreCodigo(departamento);
        departamentoRepositoryPort.buscarPorCodigo(departamento.getCodigo().trim())
                .filter(d -> !d.getId().equals(id))
                .ifPresent(d -> { throw new ReglaNegocioException("El código del departamento ya está en uso"); });
        departamentoRepositoryPort.buscarPorNombre(departamento.getNombre().trim())
                .filter(d -> !d.getId().equals(id))
                .ifPresent(d -> { throw new ReglaNegocioException("El nombre del departamento ya está en uso"); });
        departamento.setId(id);
        if (departamento.getPresupuestoMaximo() == null
                || departamento.getPresupuestoMaximo().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            departamento.setPresupuestoMaximo(anterior.getPresupuestoMaximo());
        }
        anterior.validarNuevoPresupuesto(departamento.getPresupuestoMaximo());
        departamento.setValorActualActivos(anterior.getValorActualActivos());
        departamento.setCreado(anterior.getCreado());
        return departamentoRepositoryPort.guardar(departamento);
    }

    private void validarNombreCodigo(Departamento departamento) {
        if (departamento == null) throw new DatoInvalidoException("El departamento es obligatorio");
        departamento.validar();
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Departamento departamento = buscarPorId(id);
        departamento.validarEliminacion(empleadoOut.existePorDepartamento(id));
        departamentoRepositoryPort.eliminar(id);
    }

    @Override
    public Departamento buscarPorId(Long id) {
        if (id == null) {
            throw new DatoInvalidoException("El id del departamento es obligatorio");
        }
        return departamentoRepositoryPort.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("Departamento con id " + id + " no encontrado"));
    }

    @Override
    public List<Departamento> listarTodos() {
        return departamentoRepositoryPort.listarTodos();
    }
}
