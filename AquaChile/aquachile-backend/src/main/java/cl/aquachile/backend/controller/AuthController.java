
package cl.aquachile.backend.controller;

import cl.aquachile.backend.entity.Responsable;
import cl.aquachile.backend.repository.ResponsableRepository;
import cl.aquachile.backend.security.JwtCookieAuthenticationFilter;
import cl.aquachile.backend.security.JwtTokenService;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticación", description = "Inicio, consulta y cierre de sesión interno.")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final ResponsableRepository responsableRepository;
    private final JwtTokenService jwtTokenService;
    private final boolean secureCookie;
    private final String cookieSameSite;

    public AuthController(
            AuthenticationManager authenticationManager,
            ResponsableRepository responsableRepository,
            JwtTokenService jwtTokenService,
            @Value("${security.jwt.cookie-secure:false}") boolean secureCookie,
            @Value("${security.jwt.cookie-same-site:Strict}") String cookieSameSite) {
        this.authenticationManager = authenticationManager;
        this.responsableRepository = responsableRepository;
        this.jwtTokenService = jwtTokenService;
        this.secureCookie = secureCookie;
        this.cookieSameSite = cookieSameSite;
    }

    @PostMapping("/login")
    @Operation(summary = "Iniciar sesión", description = "Valida las credenciales y establece la cookie JWT HttpOnly.")
    public Map<String, Object> login(
            @RequestBody LoginRequest request,
            jakarta.servlet.http.HttpServletResponse response) {

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.correo(), request.password()));

        response.addHeader(HttpHeaders.SET_COOKIE, crearCookie(jwtTokenService.crear(authentication),
                Duration.ofSeconds(jwtTokenService.getLifetimeSeconds())).toString());
        return obtenerDatosUsuario(authentication);
    }

    @GetMapping("/me")
    @Operation(summary = "Consultar sesión actual")
    @SecurityRequirement(name = "AquaChileCookie")
    public Map<String, Object> obtenerSesion(Authentication authentication) {
        return obtenerDatosUsuario(authentication);
    }

    private Map<String, Object> obtenerDatosUsuario(Authentication authentication) {
        Responsable responsable = responsableRepository
                .findByCorreoIgnoreCase(authentication.getName())
                .orElseThrow(() -> new RuntimeException("Responsable no encontrado"));

        return Map.of(
                "idResponsable", responsable.getIdResponsable(),
                "nombre", responsable.getNombre(),
                "correo", responsable.getCorreo(),
                "rol", responsable.getRol().getNombre()
        );
    }

    @PostMapping("/logout")
    @Operation(summary = "Cerrar sesión", description = "Expira la cookie de autenticación.")
    public Map<String, String> logout(jakarta.servlet.http.HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE,
                crearCookie("", Duration.ZERO).toString());
        return Map.of("mensaje", "Sesión cerrada correctamente");
    }

    private ResponseCookie crearCookie(String token, Duration age) {
        return ResponseCookie.from(JwtCookieAuthenticationFilter.COOKIE_NAME, token)
                .httpOnly(true)
                .secure(secureCookie)
                .sameSite(cookieSameSite)
                .path("/")
                .maxAge(age)
                .build();
    }

    public record LoginRequest(String correo, String password) {}
}
