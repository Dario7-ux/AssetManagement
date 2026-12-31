package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: el costo del activo no puede superar el presupuesto disponible. */
public class PresupuestoInsuficienteException extends ReglaNegocioException {

    public PresupuestoInsuficienteException(String mensaje) {
        super(mensaje);
    }
}
