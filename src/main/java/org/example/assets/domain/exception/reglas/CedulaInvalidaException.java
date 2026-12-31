package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: la cédula debe ser ecuatoriana y válida. */
public class CedulaInvalidaException extends ReglaNegocioException {

    public CedulaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
