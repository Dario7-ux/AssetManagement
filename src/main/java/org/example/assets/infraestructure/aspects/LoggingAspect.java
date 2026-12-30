package org.example.assets.infraestructure.aspects;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Aspect
@Component
public class LoggingAspect {

    private static final Logger log = LoggerFactory.getLogger(LoggingAspect.class);

    private int totalOperaciones = 0;
    private int totalActivosRegistrados = 0;
    private int totalAsignacionesRealizadas = 0;

    @Around("execution(* org.example.assets.application.services..*(..))")
    public Object auditarYMedirTiempo(ProceedingJoinPoint joinPoint) throws Throwable {
        long inicio = System.currentTimeMillis();
        String clase = joinPoint.getTarget().getClass().getSimpleName();
        String metodo = joinPoint.getSignature().getName();

        totalOperaciones++;
        if (metodo.startsWith("registrar") && clase.contains("Activo")) {
            totalActivosRegistrados++;
        } else if (metodo.startsWith("asignar") || metodo.startsWith("devolver")) {
            totalAsignacionesRealizadas++;
        }

        log.info("[AUDITORIA ASSET-MANAGEMENT] -> Ejecutando: {}.{}() | Total Operaciones: {} | Activos Registrados: {} | Asignaciones: {}",
                clase, metodo, totalOperaciones, totalActivosRegistrados, totalAsignacionesRealizadas);

        try {
            Object resultado = joinPoint.proceed();
            // Un Mono o Flux todavía no se ha ejecutado: se registra cuando termina.
            if (resultado instanceof Mono<?> mono) {
                return mono.doOnSuccess(valor -> registrarExito(clase, metodo, inicio))
                        .doOnError(ex -> registrarError(clase, metodo, inicio, ex));
            }
            if (resultado instanceof Flux<?> flux) {
                return flux.doOnComplete(() -> registrarExito(clase, metodo, inicio))
                        .doOnError(ex -> registrarError(clase, metodo, inicio, ex));
            }
            registrarExito(clase, metodo, inicio);
            return resultado;
        } catch (Throwable ex) {
            registrarError(clase, metodo, inicio, ex);
            throw ex;
        }
    }

    private void registrarExito(String clase, String metodo, long inicio) {
        log.info("[TIEMPO RESPUESTA] -> {}.{}() completado exitosamente en {} ms",
                clase, metodo, System.currentTimeMillis() - inicio);
    }

    private void registrarError(String clase, String metodo, long inicio, Throwable ex) {
        log.error("[ERROR AUDITORIA] -> {}.{}() fallo tras {} ms con excepcion: {} - {}",
                clase, metodo, System.currentTimeMillis() - inicio, ex.getClass().getSimpleName(), ex.getMessage());
    }
}

