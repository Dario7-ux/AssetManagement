package org.example.assets.infraestructure.entities;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.InsertOnlyProperty;
import org.springframework.data.relational.core.mapping.Table;
import lombok.*;
import org.example.assets.domain.models.EstadoActivo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Table("activos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivoEntity {

    @Id
    private Long id;

    private String codigoInventario;

    private String nombre;

    private String marca;

    private String modelo;

    private String numeroSerie;

    private BigDecimal costoAdquisicion;

    private String moneda;

    private EstadoActivo estado;

    private LocalDate fechaAdquisicion;

    private LocalDate finGarantia;

    private Long categoriaId;

    @CreatedDate
    @InsertOnlyProperty
    private LocalDateTime creado;

    @LastModifiedDate
    private LocalDateTime modificado;
}
