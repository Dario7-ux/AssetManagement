package org.example.assets.domain.exception.reglas;

import org.example.assets.domain.exception.ReglaNegocioException;

/** Regla de Negocio: una categoría con activos no se elimina. */
public class CategoriaConActivosException extends ReglaNegocioException {

    public CategoriaConActivosException(String mensaje) {
        super(mensaje);
    }
}
