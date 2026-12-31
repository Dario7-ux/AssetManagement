package org.example.assets.infraestructure.controllers.dtos;

import jakarta.validation.constraints.Size;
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
    @Size(max = 100, message = "El usuario no puede pasar de 100 caracteres")
    private String username;

    private String password;

    private String rol;

    @Email
    @Size(max = 150, message = "El correo no puede pasar de 150 caracteres")
    private String email;
    private Long empleadoId;
    private Boolean activo;
}
