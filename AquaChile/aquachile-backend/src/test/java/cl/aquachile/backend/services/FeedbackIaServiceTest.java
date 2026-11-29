package cl.aquachile.backend.services;

import cl.aquachile.backend.service.CvStorageService;
import cl.aquachile.backend.service.SolicitudEvaluacionService.ContextoAnalisis;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FeedbackIaServiceTest {

    @Test
    void informaCuandoLaClaveGratuitaDeGeminiNoEstaConfigurada() {
        FeedbackIaService service = new FeedbackIaService(mock(CvStorageService.class),
                new ObjectMapper(), "", "gemini-flash-lite");
        ContextoAnalisis contexto = new ContextoAnalisis(1L, 2L, "entrevista", "Analista",
                "Administración", "Persona Prueba", "drive:cv|cv.pdf");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> service.analizar(contexto));

        assertTrue(error.getMessage().contains("GEMINI_API_KEY"));
    }

    @Test
    void devuelveResultadoSinEvidenciaCuandoFaltaCv() {
        CvStorageService storage = mock(CvStorageService.class);
        FeedbackIaService service = new FeedbackIaService(storage, new ObjectMapper(),
                "clave-ficticia", "gemini-flash-lite");
        ContextoAnalisis contexto = new ContextoAnalisis(1L, 2L, "entrevista", "Analista",
                "Administración", "Persona Prueba", "");

        var resultado = service.analizar(contexto);

        assertEquals("SIN_EVIDENCIA", resultado.estado());
        assertNull(resultado.puntuacion());
        verifyNoInteractions(storage);
    }
}
