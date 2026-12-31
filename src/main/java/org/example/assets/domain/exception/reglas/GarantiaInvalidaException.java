package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: la garantía debe terminar después de la compra. */
public class GarantiaInvalidaException extends DatoInvalidoException {

    public GarantiaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
