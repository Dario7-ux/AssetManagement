package org.example.assets.infraestructure.adapters;

import org.example.assets.application.ports.out.NotificacionPort;
import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Asignacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;


@Component
public class NotificacionEmailAdapter implements NotificacionPort {

    private static final Logger log = LoggerFactory.getLogger(NotificacionEmailAdapter.class);

    @Value("${assetmanagement.notificaciones.destinatario:alertas@assetmanagement.com}")
    private String emailDestinatario;

    @Override
    public Mono<Void> enviarNotificacionAsignacion(Asignacion asignacion) {
        return Mono.fromRunnable(() -> {
            log.info("=== [NOTIFICACIÓN ACTA DE ENTREGA / ASIGNACIÓN DE ACTIVO] ===");
            log.info("Destinatario: {}", emailDestinatario);
            log.info("Activo: '{}' | Código: {} | Serie: {}",
                    asignacion.getActivo().getNombre(),
                    asignacion.getActivo().getCodigoInventario(),
                    asignacion.getActivo().getNumeroSerie());
            log.info("Empleado asignado: {} {}", asignacion.getEmpleado().getNombres(),
                    asignacion.getEmpleado().getApellidos());
            log.info("Fecha de Asignación: {}", asignacion.getFechaAsignacion());
            log.info("Observaciones: {}", asignacion.getObservaciones() != null ? asignacion.getObservaciones() : "N/A");
            log.info("=============================================================");
        });
    }

    @Override
    public Mono<Void> enviarNotificacionDevolucion(Asignacion asignacion) {
        return Mono.fromRunnable(() -> {
            log.info("=== [NOTIFICACIÓN DEVOLUCIÓN DE ACTIVO A INVENTARIO] ===");
            log.info("Destinatario: {}", emailDestinatario);
            log.info("Activo: '{}' ({})", asignacion.getActivo().getNombre(), asignacion.getActivo().getCodigoInventario());
            log.info("Gestor responsable: {}", asignacion.getGestor().getUsername());
            log.info("Fecha de Devolución: {}", asignacion.getFechaDevolucion());
            log.info("Estado del Activo: {}", asignacion.getActivo().getEstado());
            log.info("========================================================");
        });
    }

    @Override
    public Mono<Void> enviarAlertaGarantiaVencida(Activo activo) {
        return Mono.fromRunnable(() -> {
            log.warn("=== [NOTIFICACIÓN ALERTA: GARANTÍA DE ACTIVO VENCIDA/PRÓXIMA] ===");
            log.warn("Destinatario: {}", emailDestinatario);
            log.warn("Activo: '{}' | Código: {}", activo.getNombre(), activo.getCodigoInventario());
            log.warn("Fecha Fin Garantía: {}", activo.getFinGarantia());
            log.warn("=================================================================");
        });
    }
}
