package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: cada empleado tiene una sola cuenta. */
public class EmpleadoYaTieneCuentaException extends ReglaNegocioException {

    public EmpleadoYaTieneCuentaException(String mensaje) {
        super(mensaje);
    }
}
