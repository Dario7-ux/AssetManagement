package org.example.assets.infraestructure.config;

import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.example.assets.infraestructure.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import reactor.core.publisher.Mono;

@Configuration
public class UsuarioInicial {

    private static final Logger log = LoggerFactory.getLogger(UsuarioInicial.class);

    @Value("${assetmanagement.security.default-admin.username:admin}")
    private String adminUsername;

    @Value("${assetmanagement.security.default-admin.password:admin123}")
    private String adminPassword;

    @Value("${assetmanagement.security.default-admin.role:ADMIN}")
    private String adminRole;

    /** block() es válido aquí: corre una sola vez al arrancar, en el hilo principal. */
    @Bean
    public CommandLineRunner inicializarUsuarioAdmin(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        return args -> crearSiNoExiste(usuarioRepository, passwordEncoder).block();
    }

    private Mono<UsuarioEntity> crearSiNoExiste(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        // Si ya hay un administrador activo (aunque lo hayan renombrado) no se crea otro.
        return usuarioRepository.existeAdministradorActivo()
                .filter(existe -> !existe)
                .flatMap(sinAdministrador -> crear(usuarioRepository, passwordEncoder));
    }

    private Mono<UsuarioEntity> crear(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        return usuarioRepository.findByUsername(adminUsername)
                .switchIfEmpty(Mono.defer(() -> usuarioRepository.save(UsuarioEntity.builder()
                                .username(adminUsername)
                                .password(passwordEncoder.encode(adminPassword))
                                .rol(adminRole)
                                .activo(true)
                                .build())
                        .doOnNext(nuevo -> log.info("[USUARIO INICIAL] Usuario '{}' creado con rol '{}'",
                                adminUsername, adminRole))));
    }
}
