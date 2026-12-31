package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: la fecha límite no puede ser anterior a la asignación ni haber pasado. */
public class FechaLimiteInvalidaException extends DatoInvalidoException {

    public FechaLimiteInvalidaException(String mensaje) {
        super(mensaje);
    }
}
