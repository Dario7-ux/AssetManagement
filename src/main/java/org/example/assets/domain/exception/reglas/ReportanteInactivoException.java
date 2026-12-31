package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: solo un empleado activo puede reportar. */
public class ReportanteInactivoException extends ReglaNegocioException {

    public ReportanteInactivoException(String mensaje) {
        super(mensaje);
    }
}
