package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: siempre debe quedar un administrador activo. */
public class UltimoAdministradorException extends ReglaNegocioException {

    public UltimoAdministradorException(String mensaje) {
        super(mensaje);
    }
}
