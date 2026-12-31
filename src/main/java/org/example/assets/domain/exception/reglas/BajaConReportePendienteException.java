package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: con un reporte pendiente, el activo no puede darse de baja. */
public class BajaConReportePendienteException extends ReglaNegocioException {

    public BajaConReportePendienteException(String mensaje) {
        super(mensaje);
    }
}
