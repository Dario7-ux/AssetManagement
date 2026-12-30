package org.example.assets.infraestructure.entities;

import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.relational.core.mapping.InsertOnlyProperty;
import org.springframework.data.relational.core.mapping.Table;
import lombok.*;
import org.example.assets.domain.models.EstadoMantenimiento;
import org.example.assets.domain.models.TipoMantenimiento;

import java.time.LocalDateTime;

@Table("mantenimientos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MantenimientoEntity {
    @Id
    private Long id;

    private Long activoId;

    private Long empleadoId;

    private Long usuarioId;

    private TipoMantenimiento tipo;

    private String descripcion;

    private EstadoMantenimiento estado;

    private LocalDateTime fechaReporte;

    private LocalDateTime fechaResolucion;

    @CreatedDate
    @InsertOnlyProperty
    private LocalDateTime creado;

    @LastModifiedDate
    private LocalDateTime modificado;
}
