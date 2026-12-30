package org.example.assets.infraestructure.entities;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.InsertOnlyProperty;
import org.springframework.data.relational.core.mapping.Table;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Table("departamentos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DepartamentoEntity {

    @Id
    private Long id;

    private String codigo;

    private String nombre;

    private String edificio;

    private String piso;

    private BigDecimal presupuestoMaximo;

    private BigDecimal valorActualActivos;

    @CreatedDate
    @InsertOnlyProperty
    private LocalDateTime creado;

    @LastModifiedDate
    private LocalDateTime modificado;
}
