package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: una cuenta con rol EMPLEADO debe estar vinculada a un empleado. */
public class CuentaSinEmpleadoException extends ReglaNegocioException {

    public CuentaSinEmpleadoException(String mensaje) {
        super(mensaje);
    }
}
