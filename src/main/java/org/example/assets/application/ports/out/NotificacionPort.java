package org.example.assets.application.ports.out;

import org.example.assets.domain.models.Activo;
import org.example.assets.domain.models.Asignacion;

public interface NotificacionPort {

    void enviarNotificacionAsignacion(Asignacion asignacion);

    void enviarNotificacionDevolucion(Asignacion asignacion);

    void enviarAlertaGarantiaVencida(Activo activo);
}
