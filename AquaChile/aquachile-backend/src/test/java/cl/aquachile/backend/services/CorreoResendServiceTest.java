package cl.aquachile.backend.services;

import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.service.NuevaPostulacionEvent;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class CorreoResendServiceTest {

    private NuevaPostulacionEvent event() {
        return new NuevaPostulacionEvent(1L, "Candidato Prueba", "Piscicultura",
                "Técnico", OffsetDateTime.now());
    }

    @Test
    void omiteEnvioCuandoFaltaConfiguracion() {
        ResponsableRepository repository = mock(ResponsableRepository.class);
        new CorreoResendService(repository, "", "").notificarNuevaPostulacion(event());
        verifyNoInteractions(repository);
    }

    @Test
    void omiteEnvioCuandoNoHayEvaluadoresActivos() {
        ResponsableRepository repository = mock(ResponsableRepository.class);
        when(repository.findByRol_NombreIgnoreCaseAndActivoTrue("EVALUADOR")).thenReturn(List.of());
        new CorreoResendService(repository, "clave-ficticia", "avisos@example.com")
                .notificarNuevaPostulacion(event());
        verify(repository).findByRol_NombreIgnoreCaseAndActivoTrue("EVALUADOR");
    }
}
