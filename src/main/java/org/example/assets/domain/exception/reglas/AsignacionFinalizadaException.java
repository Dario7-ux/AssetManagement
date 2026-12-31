package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: una asignación devuelta no se devuelve otra vez. */
public class AsignacionFinalizadaException extends ReglaNegocioException {

    public AsignacionFinalizadaException(String mensaje) {
        super(mensaje);
    }
}
