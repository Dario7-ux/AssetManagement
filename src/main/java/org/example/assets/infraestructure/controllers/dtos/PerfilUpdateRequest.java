package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import lombok.Data;

@Data
public class PerfilUpdateRequest {
    @NotBlank
    private String username;

    @Email
    private String email;
    private String password;
    private String nombres;
    private String apellidos;
}
