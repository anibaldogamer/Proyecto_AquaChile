package cl.aquachile.backend.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OpenApiConfigTest {
    @Test
    void declaraDocumentacionDeLaApiYAutenticacionPorCookie() {
        OpenApiConfig config = new OpenApiConfig();
        assertNotNull(config);
        assertEquals("AquaChileCookie", OpenApiConfig.class.getAnnotation(SecurityScheme.class).name());
        assertEquals("AQUACHILE_AUTH", OpenApiConfig.class.getAnnotation(SecurityScheme.class).paramName());
        assertEquals("1.2.0", OpenApiConfig.class.getAnnotation(OpenAPIDefinition.class).info().version());
    }
}
