package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.DatoInvalidoException;

/** Regla de Negocio: solo se asigna a un empleado activo. */
public class EmpleadoInactivoException extends DatoInvalidoException {

    public EmpleadoInactivoException(String mensaje) {
        super(mensaje);
    }
}
