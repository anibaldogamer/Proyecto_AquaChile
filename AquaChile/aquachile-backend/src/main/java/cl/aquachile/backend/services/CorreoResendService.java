package cl.aquachile.backend.services;

import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.service.NuevaPostulacionEvent;
import com.resend.Resend;
import com.resend.services.emails.model.CreateEmailOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Service
public class CorreoResendService {
    private static final Logger logger = LoggerFactory.getLogger(CorreoResendService.class);

    private final ResponsableRepository responsableRepository;
    private final String apiKey;
    private final String fromEmail;

    public CorreoResendService(
            ResponsableRepository responsableRepository,
            @Value("${resend.api-key:}") String apiKey,
            @Value("${resend.from-email:}") String fromEmail) {
        this.responsableRepository = responsableRepository;
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void notificarNuevaPostulacion(NuevaPostulacionEvent postulacion) {
        if (apiKey.isBlank() || fromEmail.isBlank()) {
            logger.warn("Aviso por correo omitido para la postulación {}: falta configurar Resend.",
                    postulacion.idPostulacion());
            return;
        }

        var evaluadores = responsableRepository
                .findByRol_NombreIgnoreCaseAndActivoTrue("EVALUADOR");
        if (evaluadores.isEmpty()) {
            logger.warn("Aviso por correo omitido para la postulación {}: no hay evaluadores activos.",
                    postulacion.idPostulacion());
            return;
        }

        Resend resend = new Resend(apiKey);
        String body = "Se recibió una nueva postulación en AquaChile.\n\n"
                + "Postulación: #" + postulacion.idPostulacion() + "\n"
                + "Candidato: " + postulacion.nombreCandidato() + "\n"
                + "Familia de cargo: " + postulacion.familiaCargo() + "\n"
                + "Cargo: " + postulacion.cargo() + "\n"
                + "Fecha de recepción: " + postulacion.fechaPostulacion() + "\n\n"
                + "Ingresa al sistema AquaChile para revisar la postulación y su CV.";

        for (var evaluador : evaluadores) {
            try {
                CreateEmailOptions email = CreateEmailOptions.builder()
                        .from(fromEmail)
                        .to(evaluador.getCorreo())
                        .subject("Nueva postulación recibida | AquaChile")
                        .text(body)
                        .build();
                resend.emails().send(email);
            } catch (Exception exception) {
                logger.warn("No se pudo enviar el aviso de la postulación {} a un evaluador.",
                        postulacion.idPostulacion());
            }
        }
    }
}
