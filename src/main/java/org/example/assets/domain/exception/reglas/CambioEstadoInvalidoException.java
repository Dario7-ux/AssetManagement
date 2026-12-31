package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: el mantenimiento avanza ABIERTO, EN_PROCESO, RESUELTO, sin saltos. */
public class CambioEstadoInvalidoException extends ReglaNegocioException {

    public CambioEstadoInvalidoException(String mensaje) {
        super(mensaje);
    }
}
