package org.example.assets.infraestructure;

import org.example.assets.infraestructure.controllers.AuthController;
import org.example.assets.infraestructure.securite.JWTService;
import org.example.assets.infraestructure.securite.SecurityConfig;
import org.example.assets.infraestructure.securite.UsuarioDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.mockito.Mockito.when;

@WebFluxTest(AuthController.class)
@Import(SecurityConfig.class)
class AuthControllerTest {

    @Autowired WebTestClient cliente;
    @Autowired PasswordEncoder codificador;
    @MockitoBean JWTService jwt;
    @MockitoBean UsuarioDetailsService detalles;

    private WebTestClient.ResponseSpec login(boolean cuentaActiva, String password) {
        when(detalles.findByUsername("ana")).thenReturn(Mono.just(User.withUsername("ana")
                .password(codificador.encode("secreta1")).roles("GESTOR").disabled(!cuentaActiva).build()));
        when(jwt.generar("ana", "GESTOR", null)).thenReturn("token");
        return cliente.post().uri("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"username\":\"ana\",\"password\":\"" + password + "\"}").exchange();
    }

    @Test
    void credencialesCorrectasDevuelvenElToken() {
        login(true, "secreta1").expectStatus().isOk()
                .expectBody().jsonPath("$.results.token").isEqualTo("token");
    }

    @Test
    void contrasenaIncorrectaResponde401() {
        login(true, "otra1234").expectStatus().isUnauthorized();
    }

    @Test
    void cuentaDesactivadaResponde401ConMensajeClaro() {
        login(false, "secreta1").expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.message").isEqualTo("Tu cuenta está desactivada. Contacta al administrador");
    }
}
