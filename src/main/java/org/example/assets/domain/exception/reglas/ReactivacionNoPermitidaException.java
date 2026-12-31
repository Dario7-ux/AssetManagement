package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un activo dado de baja no puede reactivarse. */
public class ReactivacionNoPermitidaException extends ReglaNegocioException {

    public ReactivacionNoPermitidaException(String mensaje) {
        super(mensaje);
    }
}
