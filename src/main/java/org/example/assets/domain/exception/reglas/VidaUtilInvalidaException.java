package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: la vida útil va de 1 a 50 años. */
public class VidaUtilInvalidaException extends ReglaNegocioException {

    public VidaUtilInvalidaException(String mensaje) {
        super(mensaje);
    }
}
