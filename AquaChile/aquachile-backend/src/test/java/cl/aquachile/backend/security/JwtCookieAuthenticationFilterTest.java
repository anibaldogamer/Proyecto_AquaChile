package cl.aquachile.backend.security;

import jakarta.servlet.FilterChain;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtCookieAuthenticationFilterTest {

    private static final String SECRET = "secreto-de-prueba-con-32-caracteres-minimo";

    @AfterEach
    void limpiarContexto() { SecurityContextHolder.clearContext(); }

    @Test
    void autenticaConCookieJwtValida() throws Exception {
        JwtTokenService tokens = new JwtTokenService(new ObjectMapper(), SECRET, 1800);
        String token = tokens.crear(new UsernamePasswordAuthenticationToken("ana@prueba.cl", "",
                List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR"))));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new jakarta.servlet.http.Cookie(JwtCookieAuthenticationFilter.COOKIE_NAME, token));
        FilterChain chain = mock(FilterChain.class);

        new ExposedFilter(tokens).run(request, new MockHttpServletResponse(), chain);

        assertEquals("ana@prueba.cl", SecurityContextHolder.getContext().getAuthentication().getName());
        assertTrue(SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_EVALUADOR")));
        verify(chain).doFilter(any(), any());
    }

    @Test
    void continuaSinAutenticarCuandoNoHayCookie() throws Exception {
        FilterChain chain = mock(FilterChain.class);
        new ExposedFilter(new JwtTokenService(new ObjectMapper(), SECRET, 1800))
                .run(new MockHttpServletRequest(), new MockHttpServletResponse(), chain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(any(), any());
    }

    private static class ExposedFilter extends JwtCookieAuthenticationFilter {
        ExposedFilter(JwtTokenService tokens) { super(tokens); }
        void run(MockHttpServletRequest request, MockHttpServletResponse response, FilterChain chain)
                throws Exception { doFilterInternal(request, response, chain); }
    }
}
