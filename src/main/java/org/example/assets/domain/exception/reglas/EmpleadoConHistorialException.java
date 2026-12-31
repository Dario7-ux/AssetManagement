package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un empleado con historial no se elimina. */
public class EmpleadoConHistorialException extends ReglaNegocioException {

    public EmpleadoConHistorialException(String mensaje) {
        super(mensaje);
    }
}
