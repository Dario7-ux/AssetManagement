package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un departamento con empleados no se elimina. */
public class DepartamentoConEmpleadosException extends ReglaNegocioException {

    public DepartamentoConEmpleadosException(String mensaje) {
        super(mensaje);
    }
}
