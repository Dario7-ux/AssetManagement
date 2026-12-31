package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: el costo del activo debe ser mayor a cero. */
public class CostoInvalidoException extends DatoInvalidoException {

    public CostoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
