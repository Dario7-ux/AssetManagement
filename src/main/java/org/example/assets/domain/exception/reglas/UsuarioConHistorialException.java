package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: un usuario con historial no se elimina. */
public class UsuarioConHistorialException extends ReglaNegocioException {

    public UsuarioConHistorialException(String mensaje) {
        super(mensaje);
    }
}
