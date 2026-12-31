package org.example.assets.infraestructure.controllers;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.DataIntegrityViolationException;
import org.example.assets.domain.exception.ActivoNoDisponibleException;
import org.example.assets.domain.exception.DatoInvalidoException;
import org.example.assets.domain.exception.RecursoNoEncontradoException;
import org.example.assets.domain.exception.ReglaNegocioException;
import org.example.assets.infraestructure.controllers.dtos.ActionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ActionResponse<Void>> handleRecursoNoEncontrado(RecursoNoEncontradoException ex) {
        log.warn("[404 NOT FOUND] {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(ActionResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(ActivoNoDisponibleException.class)
    public ResponseEntity<ActionResponse<Void>> handleActivoNoDisponible(ActivoNoDisponibleException ex) {
        log.warn("[REGLA NEGOCIO - ACTIVO NO DISPONIBLE] {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ActionResponse.error(ex.getMessage()));
    }

    @ExceptionHandler({ReglaNegocioException.class, DatoInvalidoException.class})
    public ResponseEntity<ActionResponse<Void>> handleReglaNegocio(RuntimeException ex) {
        log.warn("[400 BAD REQUEST] {}: {}", ex.getClass().getSimpleName(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ActionResponse.error(ex.getMessage()));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ActionResponse<Void>> handleValidacionCampos(WebExchangeBindException ex) {
        String mensaje = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("[VALIDACION FALLIDA] {}", mensaje);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(ActionResponse.error(mensaje));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ActionResponse<Void>> handleBadCredentials(BadCredentialsException ex) {
        log.warn("[401 AUTH] Credenciales invalidas");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ActionResponse.error("Credenciales invalidas: usuario o contrasena incorrectos"));
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ActionResponse<Void>> handleCuentaDesactivada(DisabledException ex) {
        log.warn("[401 AUTH] Cuenta desactivada");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ActionResponse.error("Tu cuenta está desactivada. Contacta al administrador"));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ActionResponse<Void>> handleAccessDenied(AccessDeniedException ex) {
        log.warn("[403 FORBIDDEN] Acceso denegado");
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(ActionResponse.error("Acceso denegado: permisos insuficientes para esta operacion"));
    }

    /** Red de seguridad: los servicios ya revisan los repetidos, pero dos peticiones a la vez pueden cruzarse. */
    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<ActionResponse<Void>> handleDuplicado(DuplicateKeyException ex) {
        log.warn("[409 CONFLICT] {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ActionResponse.error("Ya existe un registro con esos datos"));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ActionResponse<Void>> handleIntegridad(DataIntegrityViolationException ex) {
        log.warn("[409 CONFLICT] {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ActionResponse.error("La operación no se puede completar porque los datos no son válidos o están en uso"));
    }

    /** Errores de la propia petición: JSON mal escrito, tipos incorrectos, ruta o método que no existen. */
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ActionResponse<Void>> handlePeticion(ResponseStatusException ex) {
        log.warn("[{}] {}", ex.getStatusCode().value(), ex.getMessage());
        String mensaje = switch (ex.getStatusCode().value()) {
            case 400 -> "La solicitud contiene datos no válidos";
            case 404 -> "La ruta solicitada no existe";
            case 405 -> "Esta operación no está permitida en esta ruta";
            case 415 -> "El formato de la solicitud debe ser JSON";
            default -> "No se pudo procesar la solicitud";
        };
        return ResponseEntity.status(ex.getStatusCode()).body(ActionResponse.error(mensaje));
    }

    /** El detalle queda en el log: al usuario no se le muestran datos internos. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ActionResponse<Void>> handleGeneral(Exception ex) {
        log.error("[500 ERROR INTERNO] {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ActionResponse.error("Error interno del servidor"));
    }
}
