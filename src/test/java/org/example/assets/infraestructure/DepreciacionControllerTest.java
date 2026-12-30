package org.example.assets.infraestructure;

import io.jsonwebtoken.Jwts;
import org.example.assets.application.ports.in.ConsultarDepreciacionUseCase;
import org.example.assets.application.ports.in.GestionarActivoUseCase;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.models.*;
import org.example.assets.infraestructure.controllers.DepreciacionController;
import org.example.assets.infraestructure.securite.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Comprueba que las respuestas reactivas atraviesan la seguridad JWT real. */
@WebMvcTest(DepreciacionController.class)
@Import({SecurityConfig.class, JWTFilter.class})
class DepreciacionControllerTest {

    /** Como en Tomcat, el filtro JWT debe correr dentro de la cadena de seguridad y no antes que ella. */
    @TestConfiguration
    static class SoloCadenaDeSeguridad {
        @Bean
        FilterRegistrationBean<JWTFilter> jwtFueraDeLaCadena(JWTFilter filtro) {
            FilterRegistrationBean<JWTFilter> registro = new FilterRegistrationBean<>(filtro);
            registro.setEnabled(false);
            return registro;
        }
    }

    private static final String URL = "/api/v1/activos/1/depreciacion";

    @Autowired MockMvc mvc;
    @MockitoBean JWTService jwt;
    @MockitoBean UsuarioDetailsService detalles;
    @MockitoBean UsuarioActualService usuarioActual;
    @MockitoBean ConsultarDepreciacionUseCase depreciaciones;
    @MockitoBean GestionarActivoUseCase activos;

    private Depreciacion depreciacion;

    @BeforeEach
    void preparar() {
        when(jwt.leer("token")).thenReturn(Jwts.claims().subject("ana").build());
        when(detalles.loadUserByUsername("ana"))
                .thenReturn(User.withUsername("ana").password("x").roles("EMPLEADO").build());
        Usuario usuario = new Usuario();
        usuario.setRol(Rol.EMPLEADO);
        when(usuarioActual.obtener()).thenReturn(usuario);
        when(usuarioActual.empleadoId()).thenReturn(7L);
        when(activos.estaAsignadoAEmpleado(1L, 7L)).thenReturn(true);
        depreciacion = Depreciacion.calcular(Activo.nuevo("A", "Auto", null, null, "S", new BigDecimal("20000"),
                "USD", LocalDate.parse("2025-01-01"), null,
                Categoria.nueva("V", "Vehiculos", null, 5, new BigDecimal("20"))), LocalDate.parse("2026-12-31"));
    }

    private MvcResult iniciar(String url) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer token"))
                .andExpect(request().asyncStarted()).andReturn();
    }

    @Test
    void monoDevuelveElResumen() throws Exception {
        when(depreciaciones.consultar(1L)).thenReturn(Mono.just(depreciacion).subscribeOn(Schedulers.boundedElastic()));

        mvc.perform(asyncDispatch(iniciar(URL)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.valorActual").value(12000.00))
                .andExpect(jsonPath("$.results.periodos.length()").value(2));
    }

    @Test
    void fluxDevuelveUnElementoPorAnio() throws Exception {
        when(depreciaciones.historialAnual(1L)).thenReturn(
                Flux.fromIterable(depreciacion.periodos()).subscribeOn(Schedulers.boundedElastic()));

        mvc.perform(asyncDispatch(iniciar(URL + "/anual")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].anio").value(2026));
    }

    @Test
    void errorReactivoUsaElManejadorGlobal() throws Exception {
        when(depreciaciones.consultar(1L)).thenReturn(Mono.error(new RecursoNoEncontradoException("no existe")));

        mvc.perform(asyncDispatch(iniciar(URL)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void sinTokenResponde401YActivoAjenoResponde403() throws Exception {
        mvc.perform(get(URL)).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/activos/2/depreciacion").header("Authorization", "Bearer token"))
                .andExpect(status().isForbidden());
    }
}
