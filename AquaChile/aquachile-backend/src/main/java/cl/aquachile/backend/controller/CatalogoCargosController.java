package cl.aquachile.backend.controller;

import cl.aquachile.backend.service.CatalogoCargosService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/catalogos")
@Tag(name = "Catálogos", description = "Familias de cargo y cargos disponibles.")
@SecurityRequirement(name = "AquaChileCookie")
public class CatalogoCargosController {

    private final CatalogoCargosService catalogo;

    public CatalogoCargosController(CatalogoCargosService catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/cargos")
    @Operation(summary = "Listar familias y cargos")
    public Map<String, List<String>> listarCargos() {
        return catalogo.listar();
    }
}
