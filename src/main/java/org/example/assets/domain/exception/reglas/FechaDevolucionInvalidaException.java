package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: la devolución va entre la fecha de asignación y hoy. */
public class FechaDevolucionInvalidaException extends DatoInvalidoException {

    public FechaDevolucionInvalidaException(String mensaje) {
        super(mensaje);
    }
}
