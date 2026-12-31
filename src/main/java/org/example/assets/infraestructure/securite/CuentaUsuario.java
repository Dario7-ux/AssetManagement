package org.example.assets.infraestructure.securite;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/** Cuenta autenticada con su id: el id va en el token y no cambia aunque se edite el username. */
public class CuentaUsuario extends User {

    private final Long id;

    public CuentaUsuario(Long id, String username, String password, boolean habilitada,
                         Collection<? extends GrantedAuthority> permisos) {
        super(username, password, habilitada, true, true, true, permisos);
        this.id = id;
    }

    public Long getId() {
        return id;
    }
}
