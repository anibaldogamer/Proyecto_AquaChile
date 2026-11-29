package cl.aquachile.backend.service;

import cl.aquachile.backend.entity.OfertaLaboral;
import cl.aquachile.backend.repository.OfertaLaboralRepository;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class OfertaLaboralServiceTest {

    private OfertaLaboralRepository repository;
    private OfertaLaboralService service;

    @BeforeEach
    void preparar() {
        repository = mock(OfertaLaboralRepository.class);
        service = new OfertaLaboralService(repository, new CatalogoCargosService());
    }

    @Test
    void soloAdministradorPuedeCrearOfertas() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.crear(new OfertaLaboral(), autenticacion("ROLE_ANALISTA")));

        assertEquals(403, error.getStatusCode().value());
        verifyNoInteractions(repository);
    }

    @Test
    void rechazaOfertaConCargoQueNoPerteneceAlCatalogo() {
        OfertaLaboral oferta = ofertaValida();
        oferta.setCargo("Cargo inventado");

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> service.crear(oferta, autenticacion("ROLE_ADMIN")));

        assertEquals(400, error.getStatusCode().value());
        verify(repository, never()).save(any());
    }

    @Test
    void validaModalidadCuposYRangoDeRenta() {
        OfertaLaboral modalidadInvalida = ofertaValida();
        modalidadInvalida.setModalidad("MIXTA");
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.crear(modalidadInvalida, autenticacion("ROLE_ADMIN"))).getStatusCode().value());

        OfertaLaboral sinCupos = ofertaValida();
        sinCupos.setCupos(0);
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.crear(sinCupos, autenticacion("ROLE_ADMIN"))).getStatusCode().value());

        OfertaLaboral rentaInvalida = ofertaValida();
        rentaInvalida.setRentaMinima(new java.math.BigDecimal("2000000"));
        rentaInvalida.setRentaMaxima(new java.math.BigDecimal("1000000"));
        assertEquals(400, assertThrows(ResponseStatusException.class,
                () -> service.crear(rentaInvalida, autenticacion("ROLE_ADMIN"))).getStatusCode().value());
        verify(repository, never()).save(any());
    }

    @Test
    void publicaYDespublicaOfertaExistente() {
        OfertaLaboral oferta = ofertaValida();
        when(repository.findById(6L)).thenReturn(java.util.Optional.of(oferta));
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        assertTrue(service.cambiarPublicacion(6L, true, autenticacion("ROLE_ADMIN")).isPublicada());
        assertFalse(service.cambiarPublicacion(6L, false, autenticacion("ROLE_ADMIN")).isPublicada());
    }

    @Test
    void completaFechaYGuardaOfertaValida() {
        OfertaLaboral oferta = ofertaValida();
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        OfertaLaboral guardada = service.crear(oferta, autenticacion("ROLE_ADMIN"));

        assertNotNull(guardada.getFechaPublicacion());
        assertEquals("Técnico en Acuicultura", guardada.getCargo());
        verify(repository).save(oferta);
    }

    @Test
    void publicaOfertasParaElPortalSinExigirSesion() {
        when(repository.findAllByPublicadaTrueOrderByFechaPublicacionDescIdOfertaDesc())
                .thenReturn(List.of(ofertaValida()));

        List<OfertaLaboral> resultado = service.listarPublicadas();

        assertEquals(1, resultado.size());
        verify(repository).findAllByPublicadaTrueOrderByFechaPublicacionDescIdOfertaDesc();
    }

    private OfertaLaboral ofertaValida() {
        OfertaLaboral oferta = new OfertaLaboral();
        oferta.setCargo("Técnico en Acuicultura");
        oferta.setFamiliaCargo("Piscicultura y Alevinaje");
        oferta.setUbicacion("Puerto Montt");
        oferta.setModalidad("PRESENCIAL");
        oferta.setCupos(1);
        oferta.setDescripcion("Descripción de prueba");
        oferta.setFunciones("Funciones de prueba");
        oferta.setRequisitos("Requisitos de prueba");
        oferta.setBeneficios("Beneficios de prueba");
        return oferta;
    }

    private UsernamePasswordAuthenticationToken autenticacion(String rol) {
        return new UsernamePasswordAuthenticationToken("admin@prueba.cl", "",
                List.of(new SimpleGrantedAuthority(rol)));
    }
}
