package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: con un mantenimiento pendiente, el activo no puede habilitarse. */
public class ActivoConMantenimientoPendienteException extends ReglaNegocioException {

    public ActivoConMantenimientoPendienteException(String mensaje) {
        super(mensaje);
    }
}
