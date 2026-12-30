package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Asignacion;
import reactor.core.publisher.Mono;

public interface NotificacionPort {

    Mono<Void> enviarNotificacionAsignacion(Asignacion asignacion);

    Mono<Void> enviarNotificacionDevolucion(Asignacion asignacion);

    Mono<Void> enviarAlertaGarantiaVencida(Activo activo);
}
