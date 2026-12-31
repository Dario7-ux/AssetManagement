package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un activo con historial no se elimina. */
public class ActivoConHistorialException extends ReglaNegocioException {

    public ActivoConHistorialException(String mensaje) {
        super(mensaje);
    }
}
