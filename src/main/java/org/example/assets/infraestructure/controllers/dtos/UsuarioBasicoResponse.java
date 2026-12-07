package org.example.assets.infraestructure.controllers.dtos;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class UsuarioBasicoResponse {
    Long id;
    String username;
    String rol;
}
