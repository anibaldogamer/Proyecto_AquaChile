package cl.aquachile.backend.config;

import cl.aquachile.backend.security.ResponsableUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.cors.CorsConfiguration;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SecurityConfigCoverageTest {

    private final SecurityConfig config = new SecurityConfig();

    @Test
    void codificaPasswordConBcrypt() {
        PasswordEncoder encoder = config.passwordEncoder();
        String encoded = encoder.encode("clave-de-prueba");

        assertNotEquals("clave-de-prueba", encoded);
        assertTrue(encoder.matches("clave-de-prueba", encoded));
    }

    @Test
    void configuraProviderConUsuarioYPasswordEncoder() {
        var userDetails = mock(ResponsableUserDetailsService.class);
        var provider = config.authenticationProvider(userDetails, config.passwordEncoder());

        assertInstanceOf(DaoAuthenticationProvider.class, provider);
    }

    @Test
    void configuraCorsFiltrandoOrigenesVaciosYEspacios() {
        var source = config.corsConfigurationSource(
                " http://localhost:5173, ,https://app.example.com ");
        CorsConfiguration cors = source.getCorsConfiguration(
                new MockHttpServletRequest("GET", "/api/solicitudes"));

        assertEquals(java.util.List.of("http://localhost:5173", "https://app.example.com"),
                cors.getAllowedOrigins());
        assertEquals(java.util.List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"),
                cors.getAllowedMethods());
        assertEquals(java.util.List.of("*"), cors.getAllowedHeaders());
        assertTrue(cors.getAllowCredentials());
    }

    @Test
    void exponeAuthenticationManagerDeLaConfiguracion() throws Exception {
        AuthenticationConfiguration authenticationConfiguration = mock(AuthenticationConfiguration.class);
        AuthenticationManager expected = mock(AuthenticationManager.class);
        when(authenticationConfiguration.getAuthenticationManager()).thenReturn(expected);

        assertSame(expected, config.authenticationManager(authenticationConfiguration));
    }
}
