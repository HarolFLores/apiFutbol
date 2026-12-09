package com.example.apifutbol.service;

import com.example.apifutbol.entity.ReservaCancha;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;
import java.nio.charset.StandardCharsets;

@Service
public class ReservationEmailService {
    private static final Logger log = LoggerFactory.getLogger(ReservationEmailService.class);
    private final ObjectProvider<JavaMailSender> senderProvider;
    private final String from;

    public ReservationEmailService(ObjectProvider<JavaMailSender> senderProvider,
            @Value("${spring.mail.username:}") String from) {
        this.senderProvider = senderProvider;
        this.from = from;
    }

    public void sendStatus(ReservaCancha reservation, String message) {
        if (!StringUtils.hasText(reservation.getEmailContacto())) return;
        JavaMailSender sender = senderProvider.getIfAvailable();
        if (sender == null || !StringUtils.hasText(from)) {
            log.warn("No se envió correo de reserva {}: SMTP no está configurado", reservation.getIdReserva());
            return;
        }
        String name = HtmlUtils.htmlEscape(StringUtils.hasText(reservation.getNombreContacto())
                ? reservation.getNombreContacto() : "cliente");
        String venue = HtmlUtils.htmlEscape(reservation.getCancha().getLocal().getNombreComercial());
        String status = HtmlUtils.htmlEscape(reservation.getEstadoReserva().name().replace('_', ' '));
        String body = """
                <!doctype html><html lang="es"><body style="margin:0;background:#f2f6f3;font-family:Arial,sans-serif;color:#173b2b;padding:24px">
                <main style="max-width:560px;margin:auto;background:#fff;border-radius:18px;padding:28px">
                <div style="background:#103f29;color:#9af044;padding:14px;border-radius:12px;text-align:center;font-weight:bold">RETOFUT · RESERVAS</div>
                <h2 style="color:#103f29">Hola %s</h2><p>%s</p><p><b>Sede:</b> %s<br><b>Cancha:</b> %s<br><b>Fecha:</b> %s<br><b>Horario:</b> %s–%s</p>
                <p><b>Estado:</b> %s<br><b>Pago elegido:</b> %s<br><b>Total:</b> S/ %s<br><b>Adelanto registrado:</b> S/ %s</p>
                %s
                <p style="font-size:12px;color:#64748b">Si elegiste Yape o Plin, abre la reserva en RetoFut para consultar el QR de la sede. Conserva este correo para revisar los cambios de estado.</p>
                </main></body></html>
                """.formatted(name, HtmlUtils.htmlEscape(message), venue,
                HtmlUtils.htmlEscape(reservation.getCancha().getNombreCancha()), reservation.getFechaReserva(),
                reservation.getHoraInicio(), reservation.getHoraFin(), status,
                reservation.getMetodoPago() == null ? "" : reservation.getMetodoPago().name(),
                reservation.getMontoTotal(), reservation.getMontoAdelanto(),
                reservation.getFechaLimitePago() == null ? "" : "<p><b>Paga antes de:</b> "
                        + reservation.getFechaLimitePago() + "</p>");
        try {
            MimeMessage mime = sender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mime, true, StandardCharsets.UTF_8.name());
            helper.setFrom(from);
            helper.setTo(reservation.getEmailContacto());
            helper.setSubject("RetoFut | Reserva " + status);
            helper.setText("Tu reserva en " + reservation.getCancha().getLocal().getNombreComercial()
                    + " está " + status + ". " + message, body);
            sender.send(mime);
        } catch (Exception exception) {
            log.warn("No se pudo enviar el correo de estado de reserva {}", reservation.getIdReserva(), exception);
        }
    }
}
