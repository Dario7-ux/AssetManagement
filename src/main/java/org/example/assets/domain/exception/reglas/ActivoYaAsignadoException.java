package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un activo solo tiene una asignación activa. */
public class ActivoYaAsignadoException extends ReglaNegocioException {

    public ActivoYaAsignadoException(String mensaje) {
        super(mensaje);
    }
}
