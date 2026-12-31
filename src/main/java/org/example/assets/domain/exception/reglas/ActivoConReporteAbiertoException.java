package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un activo solo tiene un reporte sin resolver a la vez. */
public class ActivoConReporteAbiertoException extends ReglaNegocioException {

    public ActivoConReporteAbiertoException(String mensaje) {
        super(mensaje);
    }
}
