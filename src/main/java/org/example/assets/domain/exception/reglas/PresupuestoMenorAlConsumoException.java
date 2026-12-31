package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: el presupuesto no puede bajar de lo ya invertido en activos. */
public class PresupuestoMenorAlConsumoException extends ReglaNegocioException {

    public PresupuestoMenorAlConsumoException(String mensaje) {
        super(mensaje);
    }
}
