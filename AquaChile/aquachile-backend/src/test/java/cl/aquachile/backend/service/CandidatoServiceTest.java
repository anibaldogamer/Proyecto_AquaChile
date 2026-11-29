package cl.aquachile.backend.service;

import cl.aquachile.backend.entity.Candidato;
import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.SolicitudEvaluacion;
import cl.aquachile.backend.repository.CandidatoRepository;
import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.repository.SolicitudEvaluacionRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CandidatoServiceTest {

    private CandidatoRepository candidatos;
    private SolicitudEvaluacionRepository solicitudes;
    private ResponsableRepository responsables;
    private CvStorageService storage;
    private CandidatoService service;

    @BeforeEach
    void preparar() {
        candidatos = mock(CandidatoRepository.class);
        solicitudes = mock(SolicitudEvaluacionRepository.class);
        responsables = mock(ResponsableRepository.class);
        storage = mock(CvStorageService.class);
        service = new CandidatoService(candidatos, solicitudes, responsables, storage,
                new CatalogoCargosService());
    }

    @Test
    void registraCandidatoCVYSolicitudAsociada() {
        Responsable responsable = new Responsable();
        when(responsables.findByCorreoIgnoreCase("analista@prueba.cl"))
                .thenReturn(Optional.of(responsable));
        when(candidatos.save(any())).thenAnswer(invocation -> {
            Candidato candidato = invocation.getArgument(0);
            if (candidato.getIdCandidato() == null) candidato.setIdCandidato(9L);
            return candidato;
        });
        when(storage.subirCv(eq(9L), eq("Luis Soto"), any())).thenReturn("drive://candidatos/9/cv.pdf");

        Candidato result = service.registrarCandidato(" Luis Soto ", " luis@prueba.cl ", " 999 ",
                "Técnico en Acuicultura", "Piscicultura y Alevinaje", "Observación de prueba",
                "analista@prueba.cl", new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1}));

        assertEquals("Luis Soto", result.getNombre());
        assertEquals("luis@prueba.cl", result.getCorreo());
        assertEquals("drive://candidatos/9/cv.pdf", result.getCvPath());
        verify(candidatos, times(2)).save(result);
        verify(solicitudes).save(argThat(s -> s.getCandidato() == result
                && s.getResponsable() == responsable && "Pendiente".equals(s.getEstado())
                && "Observación de prueba".equals(s.getObservaciones())));
    }

    @Test
    void rechazaCargoAjenoAlCatalogo() {
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.registrarCandidato("Luis", "luis@prueba.cl", "999", "Cargo X",
                        "Piscicultura y Alevinaje", null, "analista@prueba.cl",
                        new MockMultipartFile("cvFile", "cv.pdf", "application/pdf", new byte[]{1})));
        verifyNoInteractions(candidatos, storage, solicitudes, responsables);
    }
}
