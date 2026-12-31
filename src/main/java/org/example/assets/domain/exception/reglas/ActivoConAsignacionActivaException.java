package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: con una asignación activa, el activo no puede liberarse ni darse de baja. */
public class ActivoConAsignacionActivaException extends ReglaNegocioException {

    public ActivoConAsignacionActivaException(String mensaje) {
        super(mensaje);
    }
}
