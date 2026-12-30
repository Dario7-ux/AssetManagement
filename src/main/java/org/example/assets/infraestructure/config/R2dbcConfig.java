package org.example.assets.infraestructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.config.EnableR2dbcAuditing;

/** Llena las columnas creado y modificado (@CreatedDate y @LastModifiedDate). */
@Configuration
@EnableR2dbcAuditing
public class R2dbcConfig {
}
