package org.example.assets.infraestructure;

import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.dao.DuplicateKeyException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import org.example.assets.application.ports.in.ConsultarDepreciacionUseCase;
import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.models.*;
import org.example.assets.infraestructure.controllers.DepreciacionController;
import org.example.assets.infraestructure.securite.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.Mockito.*;

/** Comprueba que las respuestas reactivas atraviesan la seguridad JWT real. */
@WebFluxTest(DepreciacionController.class)
@Import({SecurityConfig.class, UsuarioActualService.class})
class DepreciacionControllerTest {

    private static final String URL = "/api/v1/activos/1/depreciacion";

    @Autowired WebTestClient cliente;
    @MockitoBean JWTService jwt;
    @MockitoBean UsuarioDetailsService detalles;
    @MockitoBean UsuarioIn usuarios;
    @MockitoBean ConsultarDepreciacionUseCase depreciaciones;
    @MockitoBean GestionarActivoUseCase activos;

    private Depreciacion depreciacion;

    @BeforeEach
    void preparar() {
        when(jwt.leer("token")).thenReturn(Jwts.claims().subject("ana").build());
        when(jwt.leer("roto")).thenThrow(new MalformedJwtException("roto"));
        cuenta(true);
        Empleado empleado = new Empleado();
        empleado.setId(7L);
        Usuario usuario = Usuario.nuevo("ana", "x", Rol.EMPLEADO);
        usuario.setEmpleado(empleado);
        when(usuarios.buscarPorUsername("ana")).thenReturn(Mono.just(usuario));
        when(activos.estaAsignadoAEmpleado(1L, 7L)).thenReturn(Mono.just(true));
        when(activos.estaAsignadoAEmpleado(2L, 7L)).thenReturn(Mono.just(false));
        depreciacion = Depreciacion.calcular(Activo.nuevo("A", "Auto", null, null, "S", new BigDecimal("20000"),
                "USD", LocalDate.parse("2025-01-01"), null,
                Categoria.nueva("V", "Vehiculos", null, 5, new BigDecimal("20"))), LocalDate.parse("2026-12-31"));
    }

    private void cuenta(boolean activa) {
        when(detalles.findByUsername("ana")).thenReturn(Mono.just(
                User.withUsername("ana").password("x").roles("EMPLEADO").disabled(!activa).build()));
    }

    private WebTestClient.ResponseSpec pedir(String url, String token) {
        return cliente.get().uri(url).header("Authorization", "Bearer " + token).exchange();
    }

    @Test
    void monoDevuelveElResumen() {
        when(depreciaciones.consultar(1L)).thenReturn(Mono.just(depreciacion));

        pedir(URL, "token").expectStatus().isOk().expectBody()
                .jsonPath("$.results.valorActual").isEqualTo(12000.00)
                .jsonPath("$.results.periodos.length()").isEqualTo(2);
    }

    @Test
    void fluxDevuelveUnElementoPorAnio() {
        when(depreciaciones.historialAnual(1L)).thenReturn(Flux.fromIterable(depreciacion.periodos()));

        pedir(URL + "/anual", "token").expectStatus().isOk().expectBody()
                .jsonPath("$[1].anio").isEqualTo(2026);
    }

    @Test
    void errorReactivoUsaElManejadorGlobal() {
        when(depreciaciones.consultar(1L)).thenReturn(Mono.error(new RecursoNoEncontradoException("no existe")));

        pedir(URL, "token").expectStatus().isNotFound().expectBody()
                .jsonPath("$.success").isEqualTo(false);
    }

    @Test
    void sinTokenValidoOConCuentaInactivaResponde401() {
        cliente.get().uri(URL).exchange().expectStatus().isUnauthorized()
                .expectBody().jsonPath("$.message").isEqualTo("No autorizado");
        pedir(URL, "roto").expectStatus().isUnauthorized();
        cuenta(false);
        pedir(URL, "token").expectStatus().isUnauthorized();
        verifyNoInteractions(depreciaciones);
    }

    @Test
    void activoAjenoResponde403() {
        pedir("/api/v1/activos/2/depreciacion", "token").expectStatus().isEqualTo(HttpStatus.FORBIDDEN);
        verifyNoInteractions(depreciaciones);
    }

    @Test
    void losErroresNoMuestranDetallesInternos() {
        pedir("/api/v1/activos/abc/depreciacion", "token").expectStatus().isBadRequest().expectBody()
                .jsonPath("$.message").isEqualTo("La solicitud contiene datos no válidos");
        pedir("/api/v1/noexiste", "token").expectStatus().isNotFound().expectBody()
                .jsonPath("$.message").isEqualTo("La ruta solicitada no existe");
        when(depreciaciones.consultar(1L)).thenReturn(Mono.error(new DuplicateKeyException("INSERT INTO tabla")));
        pedir(URL, "token").expectStatus().isEqualTo(HttpStatus.CONFLICT).expectBody()
                .jsonPath("$.message").isEqualTo("Ya existe un registro con esos datos");
        when(depreciaciones.consultar(1L)).thenReturn(Mono.error(new IllegalStateException("SELECT clave")));
        pedir(URL, "token").expectStatus().is5xxServerError().expectBody()
                .jsonPath("$.message").isEqualTo("Error interno del servidor");
    }

    @Test
    void elTokenSigueSirviendoDespuesDeCambiarElUsername() {
        when(jwt.leer("con-id")).thenReturn(Jwts.claims().subject("nombre-anterior").add("uid", 9).build());
        when(detalles.findById(9L)).thenReturn(Mono.just(new CuentaUsuario(9L, "ana", "x", true,
                List.of(new SimpleGrantedAuthority("ROLE_EMPLEADO")))));
        when(depreciaciones.consultar(1L)).thenReturn(Mono.just(depreciacion));

        pedir(URL, "con-id").expectStatus().isOk();
    }
}
