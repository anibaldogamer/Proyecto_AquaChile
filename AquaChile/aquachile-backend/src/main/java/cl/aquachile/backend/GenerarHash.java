package cl.aquachile.backend;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public class GenerarHash {

    public static void main(String[] args) {
        String password = System.getenv("AQUACHILE_TEST_PASSWORD");
        System.out.println(generarHash(password));
    }

    static String generarHash(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalStateException(
                    "Define la variable AQUACHILE_TEST_PASSWORD primero."
            );
        }
        return new BCryptPasswordEncoder().encode(password);
    }
}
