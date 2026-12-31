package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: la compra no puede ser futura ni posterior a la entrega del activo. */
public class FechaCompraInvalidaException extends DatoInvalidoException {

    public FechaCompraInvalidaException(String mensaje) {
        super(mensaje);
    }
}
