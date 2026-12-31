package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: solo reporta el empleado que tiene el activo. */
public class ReportanteNoAutorizadoException extends ReglaNegocioException {

    public ReportanteNoAutorizadoException(String mensaje) {
        super(mensaje);
    }
}
