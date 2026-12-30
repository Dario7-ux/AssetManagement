package org.example.assets.infraestructure.entities;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.InsertOnlyProperty;
import org.springframework.data.relational.core.mapping.Table;
import lombok.*;

import java.time.LocalDateTime;

@Table("usuarios")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsuarioEntity {

    @Id
    private Long id;

    private String username;

    private String email;

    private String password;

    private String rol;

    private Long empleadoId;

    private Boolean activo;

    @CreatedDate
    @InsertOnlyProperty
    private LocalDateTime creado;

    @LastModifiedDate
    private LocalDateTime modificado;
}
