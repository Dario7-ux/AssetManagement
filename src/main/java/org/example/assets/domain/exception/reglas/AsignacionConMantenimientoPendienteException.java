package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: no se asigna un activo con mantenimiento pendiente. */
public class AsignacionConMantenimientoPendienteException extends ReglaNegocioException {

    public AsignacionConMantenimientoPendienteException(String mensaje) {
        super(mensaje);
    }
}
