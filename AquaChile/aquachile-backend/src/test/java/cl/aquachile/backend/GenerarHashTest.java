package cl.aquachile.backend;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;

class GenerarHashTest {
    @Test
    void exigeUnaClaveYGeneraUnHashBcryptVerificable() {
        assertThrows(IllegalStateException.class, () -> GenerarHash.generarHash(null));
        assertThrows(IllegalStateException.class, () -> GenerarHash.generarHash("  "));

        String hash = GenerarHash.generarHash("clave-demo-segura");
        assertNotEquals("clave-demo-segura", hash);
        assertTrue(new BCryptPasswordEncoder().matches("clave-demo-segura", hash));
    }
}
