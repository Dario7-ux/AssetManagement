package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: los códigos, nombres, series, cédulas, usuarios y correos no se repiten. */
public class DatoDuplicadoException extends ReglaNegocioException {

    public DatoDuplicadoException(String mensaje) {
        super(mensaje);
    }
}
