package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un empleado con activos asignados no puede desactivarse. */
public class EmpleadoConActivosAsignadosException extends ReglaNegocioException {

    public EmpleadoConActivosAsignadosException(String mensaje) {
        super(mensaje);
    }
}
