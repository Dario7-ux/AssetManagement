package org.example.assets.application.ports.in;

import org.example.assets.domain.models.Departamento;

import java.util.List;

public interface DepartamentoUseCase {

    Departamento registrar(Departamento departamento);

    Departamento actualizar(Long id, Departamento departamento);

    void eliminar(Long id);

    Departamento buscarPorId(Long id);

    List<Departamento> listarTodos();
}
