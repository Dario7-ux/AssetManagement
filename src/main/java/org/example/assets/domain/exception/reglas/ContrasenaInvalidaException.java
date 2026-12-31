package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: la contraseña tiene entre 6 y 72 caracteres. */
public class ContrasenaInvalidaException extends ReglaNegocioException {

    public ContrasenaInvalidaException(String mensaje) {
        super(mensaje);
    }
}
