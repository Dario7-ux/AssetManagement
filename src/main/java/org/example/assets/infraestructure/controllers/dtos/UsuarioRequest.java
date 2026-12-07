package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Email;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioRequest {

    @NotBlank(message = "El username es obligatorio")
    private String username;

    private String password;

    private String rol;

    @Email
    private String email;
    private Long empleadoId;
    private Boolean activo;
}
