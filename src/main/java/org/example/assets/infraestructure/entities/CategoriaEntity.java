package org.example.assets.infraestructure.entities;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.InsertOnlyProperty;
import org.springframework.data.relational.core.mapping.Table;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Table("categorias")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CategoriaEntity {

    @Id
    private Long id;

    private String codigo;

    private String nombre;

    private String descripcion;

    private Integer vidaUtilAnios;

    private BigDecimal tasaDepreciacionAnual;

    private Integer stockMinimo;

    @CreatedDate
    @InsertOnlyProperty
    private LocalDateTime creado;

    @LastModifiedDate
    private LocalDateTime modificado;
}
