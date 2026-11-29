package cl.aquachile.backend.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(
        title = "AquaChile - API de Reclutamiento y Selección",
        version = "1.2.0",
        description = "API REST para ofertas, postulaciones, candidatos y evaluaciones psicolaborales. "
                + "Las operaciones internas requieren iniciar sesión; la decisión de contratación siempre es humana."))
@SecurityScheme(name = "AquaChileCookie", type = SecuritySchemeType.APIKEY,
        in = SecuritySchemeIn.COOKIE, paramName = "AQUACHILE_AUTH",
        description = "Cookie HttpOnly emitida por /api/auth/login.")
public class OpenApiConfig { }
