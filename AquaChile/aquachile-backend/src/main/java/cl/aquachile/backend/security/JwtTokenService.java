package cl.aquachile.backend.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
public class JwtTokenService {
    private static final String ALGORITHM = "HmacSHA256";
    private static final String HEADER = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9";
    private static final Base64.Encoder ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder DECODER = Base64.getUrlDecoder();

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final long lifetimeSeconds;

    public JwtTokenService(
            ObjectMapper objectMapper,
            @Value("${security.jwt.secret:}") String secret,
            @Value("${security.jwt.lifetime-seconds:1800}") long lifetimeSeconds) {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres.");
        }
        if (lifetimeSeconds < 60) {
            throw new IllegalStateException("La duración del JWT debe ser de al menos 60 segundos.");
        }
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.lifetimeSeconds = lifetimeSeconds;
    }

    public String crear(Authentication authentication) {
        long now = Instant.now().getEpochSecond();
        List<String> roles = authentication.getAuthorities().stream()
                .map(authority -> authority.getAuthority().replaceFirst("^ROLE_", ""))
                .toList();
        Map<String, Object> claims = new HashMap<>();
        claims.put("sub", authentication.getName());
        claims.put("roles", roles);
        claims.put("iat", now);
        claims.put("exp", now + lifetimeSeconds);
        String body = ENCODER.encodeToString(objectMapper.writeValueAsBytes(claims));
        String unsigned = HEADER + "." + body;
        return unsigned + "." + ENCODER.encodeToString(firmar(unsigned));
    }

    public long getLifetimeSeconds() {
        return lifetimeSeconds;
    }

    public Claims validar(String token) {
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3 || !HEADER.equals(parts[0])) return null;

            String unsigned = parts[0] + "." + parts[1];
            byte[] providedSignature = DECODER.decode(parts[2]);
            if (!MessageDigest.isEqual(firmar(unsigned), providedSignature)) return null;

            JsonNode payload = objectMapper.readTree(DECODER.decode(parts[1]));
            String subject = payload.path("sub").asText("");
            long expiry = payload.path("exp").asLong(0);
            JsonNode rolesNode = payload.path("roles");
            if (subject.isBlank() || expiry <= Instant.now().getEpochSecond() || !rolesNode.isArray()) {
                return null;
            }

            List<String> roles = new ArrayList<>();
            for (JsonNode role : rolesNode) {
                String value = role.asText("");
                if (value.matches("[A-Z0-9_]+")) roles.add(value);
            }
            if (roles.isEmpty()) return null;
            return new Claims(subject, roles);
        } catch (Exception ignored) {
            return null;
        }
    }

    private byte[] firmar(String value) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(secret, ALGORITHM));
            return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo firmar el JWT.", e);
        }
    }

    public record Claims(String subject, List<String> roles) { }
}
