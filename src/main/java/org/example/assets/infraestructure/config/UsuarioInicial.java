package org.example.assets.infraestructure.config;

import org.example.assets.infraestructure.entities.UsuarioEntity;
import org.example.assets.infraestructure.repository.UsuarioJpaRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Configuration
public class UsuarioInicial {

    private static final Logger log = LoggerFactory.getLogger(UsuarioInicial.class);

    @Value("${assetmanagement.security.default-admin.username:admin}")
    private String adminUsername;

    @Value("${assetmanagement.security.default-admin.password:admin123}")
    private String adminPassword;

    @Value("${assetmanagement.security.default-admin.role:ADMIN}")
    private String adminRole;

    @Bean
    public CommandLineRunner inicializarUsuarioAdmin(UsuarioJpaRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            sincronizarUsuario(usuarioRepository, passwordEncoder, adminUsername, adminPassword, adminRole);
        };
    }

    @Transactional
    public void sincronizarUsuario(UsuarioJpaRepository usuarioRepository, PasswordEncoder passwordEncoder,
                                   String username, String rawPassword, String rol) {
        if (usuarioRepository.findByUsername(username).isPresent()) return;
        UsuarioEntity nuevo = UsuarioEntity.builder()
                .username(username)
                .password(passwordEncoder.encode(rawPassword))
                .rol(rol)
                .activo(true)
                .creado(LocalDateTime.now())
                .modificado(LocalDateTime.now())
                .build();
        usuarioRepository.saveAndFlush(nuevo);
        log.info("[USUARIO INICIAL] Usuario '{}' creado con rol '{}'", username, rol);
    }
}
