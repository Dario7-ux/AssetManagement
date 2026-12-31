package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: solo ADMIN o GESTOR pueden asignar activos. */
public class RolNoPuedeAsignarException extends ReglaNegocioException {

    public RolNoPuedeAsignarException(String mensaje) {
        super(mensaje);
    }
}
