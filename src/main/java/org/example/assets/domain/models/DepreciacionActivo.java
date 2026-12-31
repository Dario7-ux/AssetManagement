package org.example.assets.domain.models;

/** Un activo junto con su depreciación calculada hasta hoy. */
public record DepreciacionActivo(Activo activo, Depreciacion depreciacion) {
}
