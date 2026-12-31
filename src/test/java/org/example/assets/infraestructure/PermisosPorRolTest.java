package org.example.assets.infraestructure;

import io.jsonwebtoken.Jwts;
import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.application.ports.in.UsuarioIn;
import org.example.assets.infraestructure.controllers.PerfilController;
import org.example.assets.infraestructure.securite.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.when;

/** Comprueba qué roles deja pasar la seguridad en cada acción. */
@WebFluxTest(PerfilController.class)
@Import({SecurityConfig.class, UsuarioActualService.class})
class PermisosPorRolTest {

    @Autowired WebTestClient cliente;
    @MockitoBean JWTService jwt;
    @MockitoBean UsuarioDetailsService detalles;
    @MockitoBean UsuarioIn usuarios;
    @MockitoBean GestionarActivoUseCase activos;

    @ParameterizedTest(name = "{0} {1}: ADMIN={2} GESTOR={3} EMPLEADO={4}")
    @CsvSource({
            "GET,    /usuarios,                true,  false, false",
            "POST,   /usuarios,                true,  false, false",
            "PUT,    /usuarios/1,              true,  false, false",
            "DELETE, /usuarios/1,              true,  false, false",
            "GET,    /empleados,               true,  false, false",
            "GET,    /empleados/directorio,    true,  true,  false",
            "GET,    /empleados/1,             true,  true,  false",
            "POST,   /empleados,               true,  false, false",
            "PUT,    /empleados/1,             true,  false, false",
            "DELETE, /empleados/1,             true,  false, false",
            "GET,    /departamentos,           true,  true,  false",
            "GET,    /departamentos/1,         true,  true,  false",
            "POST,   /departamentos,           true,  false, false",
            "PUT,    /departamentos/1,         true,  false, false",
            "DELETE, /departamentos/1,         true,  false, false",
            "GET,    /categorias,              true,  true,  false",
            "GET,    /categorias/1,            true,  true,  false",
            "POST,   /categorias,              true,  false, false",
            "PUT,    /categorias/1,            true,  false, false",
            "DELETE, /categorias/1,            true,  false, false",
            "GET,    /activos,                 true,  true,  false",
            "GET,    /activos/1,               true,  true,  true",
            "POST,   /activos,                 true,  true,  false",
            "PUT,    /activos/1,               true,  true,  false",
            "PUT,    /activos/1/estado,        true,  true,  false",
            "DELETE, /activos/1,               true,  true,  false",
            "GET,    /depreciaciones,          true,  true,  false",
            "GET,    /asignaciones,            true,  true,  false",
            "GET,    /asignaciones/empleado/1, true,  true,  false",
            "GET,    /asignaciones/mis,        false, false, true",
            "POST,   /asignaciones,            true,  true,  false",
            "PUT,    /asignaciones/1/devolver, true,  true,  false",
            "GET,    /mantenimientos,          true,  true,  true",
            "POST,   /mantenimientos,          false, false, true",
            "PUT,    /mantenimientos/1/estado, true,  true,  false"
    })
    void cadaRolSoloHaceLoSuyo(String metodo, String ruta, boolean admin, boolean gestor, boolean empleado) {
        comprobar("ADMIN", metodo, ruta, admin);
        comprobar("GESTOR", metodo, ruta, gestor);
        comprobar("EMPLEADO", metodo, ruta, empleado);
    }

    /** Aquí no se cargan los demás controladores: si la seguridad deja pasar, responde algo distinto de 401 y 403. */
    private void comprobar(String rol, String metodo, String ruta, boolean permitido) {
        when(jwt.leer(rol)).thenReturn(Jwts.claims().subject(rol).build());
        when(detalles.findByUsername(rol)).thenReturn(Mono.just(
                User.withUsername(rol).password("x").roles(rol).build()));

        int estado = cliente.method(HttpMethod.valueOf(metodo)).uri("/api/v1" + ruta)
                .header("Authorization", "Bearer " + rol)
                .exchange().returnResult(String.class).getStatus().value();

        assertNotEquals(401, estado, rol);
        if (permitido) assertNotEquals(403, estado, rol);
        else assertEquals(403, estado, rol);
    }
}
