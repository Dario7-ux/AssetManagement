package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un empleado con activos asignados no cambia de departamento. */
public class CambioDepartamentoNoPermitidoException extends ReglaNegocioException {

    public CambioDepartamentoNoPermitidoException(String mensaje) {
        super(mensaje);
    }
}
