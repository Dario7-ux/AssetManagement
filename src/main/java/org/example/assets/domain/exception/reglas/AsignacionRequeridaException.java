package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un activo solo queda asignado por medio de una asignación. */
public class AsignacionRequeridaException extends ReglaNegocioException {

    public AsignacionRequeridaException(String mensaje) {
        super(mensaje);
    }
}
