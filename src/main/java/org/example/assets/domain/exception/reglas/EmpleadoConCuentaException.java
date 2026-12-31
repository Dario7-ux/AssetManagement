package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un empleado con cuenta de usuario no se elimina. */
public class EmpleadoConCuentaException extends ReglaNegocioException {

    public EmpleadoConCuentaException(String mensaje) {
        super(mensaje);
    }
}
