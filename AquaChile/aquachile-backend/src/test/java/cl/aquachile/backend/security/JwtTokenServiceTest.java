package cl.aquachile.backend.security;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class JwtTokenServiceTest {

    private static final String SECRET = "secreto-de-prueba-con-32-caracteres-minimo";

    @Test
    void creaYValidaTokenConUsuarioYRol() {
        JwtTokenService service = new JwtTokenService(new ObjectMapper(), SECRET, 1800);
        var usuario = new UsernamePasswordAuthenticationToken("evaluador@prueba.cl", "",
                List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR")));

        String token = service.crear(usuario);
        JwtTokenService.Claims claims = service.validar(token);

        assertNotNull(claims);
        assertEquals("evaluador@prueba.cl", claims.subject());
        assertEquals(List.of("EVALUADOR"), claims.roles());
    }

    @Test
    void rechazaTokenModificado() {
        JwtTokenService service = new JwtTokenService(new ObjectMapper(), SECRET, 1800);
        var usuario = new UsernamePasswordAuthenticationToken("evaluador@prueba.cl", "",
                List.of(new SimpleGrantedAuthority("ROLE_EVALUADOR")));
        String token = service.crear(usuario);
        String tokenAlterado = token.substring(0, token.length() - 2) + "xx";

        assertNull(service.validar(tokenAlterado));
    }

    @Test
    void exigeUnaClaveDeAlMenos32Caracteres() {
        assertThrows(IllegalStateException.class,
                () -> new JwtTokenService(new ObjectMapper(), "muy-corta", 1800));
    }
}
