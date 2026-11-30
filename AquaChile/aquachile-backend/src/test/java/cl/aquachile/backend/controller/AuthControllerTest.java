package cl.aquachile.backend.controller;

import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.entity.Rol;
import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.security.JwtTokenService;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthControllerTest {

    @Test
    void loginEmiteCookieHttpOnlyYDevuelvePerfil() {
        AuthenticationManager manager = mock(AuthenticationManager.class);
        ResponsableRepository responsables = mock(ResponsableRepository.class);
        JwtTokenService jwt = mock(JwtTokenService.class);
        Authentication authentication = new UsernamePasswordAuthenticationToken("ana@prueba.cl", "");
        Responsable responsable = responsable();
        when(manager.authenticate(any())).thenReturn(authentication);
        when(jwt.crear(authentication)).thenReturn("jwt-de-prueba");
        when(jwt.getLifetimeSeconds()).thenReturn(1200L);
        when(responsables.findByCorreoIgnoreCase("ana@prueba.cl")).thenReturn(Optional.of(responsable));
        AuthController controller = new AuthController(manager, responsables, jwt, false, "Strict");
        MockHttpServletResponse response = new MockHttpServletResponse();

        var body = controller.login(new AuthController.LoginRequest("ana@prueba.cl", "clave"), response);

        assertEquals("Ana Prueba", body.get("nombre"));
        assertEquals("EVALUADOR", body.get("rol"));
        assertTrue(response.getHeader(HttpHeaders.SET_COOKIE).contains("HttpOnly"));
        assertTrue(response.getHeader(HttpHeaders.SET_COOKIE).contains("jwt-de-prueba"));
    }

    @Test
    void logoutExpiraLaCookieDeSesion() {
        AuthController controller = new AuthController(mock(AuthenticationManager.class),
                mock(ResponsableRepository.class), mock(JwtTokenService.class), false, "Strict");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertEquals("Sesión cerrada correctamente", controller.logout(response).get("mensaje"));
        assertTrue(response.getHeader(HttpHeaders.SET_COOKIE).contains("Max-Age=0"));
    }

    private Responsable responsable() {
        Rol rol = new Rol();
        rol.setNombre("EVALUADOR");
        Responsable responsable = new Responsable();
        responsable.setIdResponsable(2L);
        responsable.setNombre("Ana Prueba");
        responsable.setCorreo("ana@prueba.cl");
        responsable.setRol(rol);
        return responsable;
    }
}
