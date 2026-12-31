package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: la asignación no puede ser futura ni anterior a la compra. */
public class FechaAsignacionInvalidaException extends DatoInvalidoException {

    public FechaAsignacionInvalidaException(String mensaje) {
        super(mensaje);
    }
}
