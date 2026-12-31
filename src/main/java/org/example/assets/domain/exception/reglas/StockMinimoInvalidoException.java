package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: el stock mínimo no puede ser negativo. */
public class StockMinimoInvalidoException extends ReglaNegocioException {

    public StockMinimoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
