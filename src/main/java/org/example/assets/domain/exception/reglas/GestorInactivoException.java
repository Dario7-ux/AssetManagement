package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: quien asigna debe tener la cuenta activa. */
public class GestorInactivoException extends DatoInvalidoException {

    public GestorInactivoException(String mensaje) {
        super(mensaje);
    }
}
