package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: la tasa debe ser mayor a 0 % y no pasar de 100 %. */
public class TasaDepreciacionInvalidaException extends ReglaNegocioException {

    public TasaDepreciacionInvalidaException(String mensaje) {
        super(mensaje);
    }
}
