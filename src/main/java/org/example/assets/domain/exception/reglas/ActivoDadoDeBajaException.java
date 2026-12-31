package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un activo dado de baja no puede ir a mantenimiento. */
public class ActivoDadoDeBajaException extends ReglaNegocioException {

    public ActivoDadoDeBajaException(String mensaje) {
        super(mensaje);
    }
}
