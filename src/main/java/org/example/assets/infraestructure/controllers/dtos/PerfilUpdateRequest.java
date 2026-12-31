package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class PerfilUpdateRequest {
    @NotBlank
    @Size(max = 100, message = "El usuario no puede pasar de 100 caracteres")
    private String username;

    @Email
    @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
    private String email;
    private String password;
    @Size(max = 100, message = "El nombre no puede pasar de 100 caracteres")
    private String nombres;
    @Size(max = 100, message = "El apellido no puede pasar de 100 caracteres")
    private String apellidos;
}
