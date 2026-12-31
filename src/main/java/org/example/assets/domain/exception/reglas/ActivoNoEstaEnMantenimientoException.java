package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: solo un activo en mantenimiento puede retomar su asignación. */
public class ActivoNoEstaEnMantenimientoException extends ReglaNegocioException {

    public ActivoNoEstaEnMantenimientoException(String mensaje) {
        super(mensaje);
    }
}
