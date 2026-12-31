package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un mantenimiento resuelto no se reabre. */
public class MantenimientoResueltoException extends ReglaNegocioException {

    public MantenimientoResueltoException(String mensaje) {
        super(mensaje);
    }
}
