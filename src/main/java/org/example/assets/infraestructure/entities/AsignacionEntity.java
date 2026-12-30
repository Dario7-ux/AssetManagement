package org.example.assets.infraestructure.entities;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.InsertOnlyProperty;
import org.springframework.data.relational.core.mapping.Table;
import lombok.*;
import org.example.assets.domain.models.EstadoAsignacion;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Table("asignaciones")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AsignacionEntity {

    @Id
    private Long id;

    private Long activoId;

    private Long empleadoId;

    private Long gestorId;

    private LocalDate fechaAsignacion;

    private LocalDate fechaDevolucion;

    private Boolean esPrestamo;

    private LocalDate fechaLimiteDevolucion;

    private EstadoAsignacion estadoAsignacion;

    private String observaciones;

    @CreatedDate
    @InsertOnlyProperty
    private LocalDateTime creado;

    @LastModifiedDate
    private LocalDateTime modificado;
}
