package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: un préstamo necesita fecha límite. */
public class PrestamoSinFechaLimiteException extends DatoInvalidoException {

    public PrestamoSinFechaLimiteException(String mensaje) {
        super(mensaje);
    }
}
