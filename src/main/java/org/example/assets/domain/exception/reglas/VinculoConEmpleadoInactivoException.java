package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: una cuenta no se vincula a un empleado desactivado. */
public class VinculoConEmpleadoInactivoException extends ReglaNegocioException {

    public VinculoConEmpleadoInactivoException(String mensaje) {
        super(mensaje);
    }
}
