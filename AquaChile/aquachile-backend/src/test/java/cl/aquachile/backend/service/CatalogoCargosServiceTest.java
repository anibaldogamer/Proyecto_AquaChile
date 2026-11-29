package cl.aquachile.backend.service;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class CatalogoCargosServiceTest {

    private final CatalogoCargosService service = new CatalogoCargosService();

    @Test
    void incluyeCargosDisponiblesPorFamilia() {
        assertTrue(service.contiene("Piscicultura y Alevinaje", "Técnico en Acuicultura"));
        assertFalse(service.contiene("Piscicultura y Alevinaje", "Cargo no disponible"));
    }

    @Test
    void rechazaCargosQueNoCorrespondenALaFamilia() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.validar("Familia desconocida", "Cargo inventado"));

        assertEquals(400, error.getStatusCode().value());
    }
}
