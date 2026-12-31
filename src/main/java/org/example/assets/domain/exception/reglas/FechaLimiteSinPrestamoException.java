package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: solo los préstamos tienen fecha límite. */
public class FechaLimiteSinPrestamoException extends DatoInvalidoException {

    public FechaLimiteSinPrestamoException(String mensaje) {
        super(mensaje);
    }
}
