package cl.aquachile.backend.service;

import java.util.LinkedHashMap;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class CatalogoCargosService {

    private static final Map<String, List<String>> CARGOS_POR_FAMILIA;

    static {
        Map<String, List<String>> catalogo = new LinkedHashMap<>();
        catalogo.put("Operaciones Marítimas y Cosecha", List.of(
                "Patrón de Nave Menor", "Tripulante de Cubierta", "Jefe de Centro de Cultivo",
                "Supervisor de Cosecha", "Operador de Cosecha"));
        catalogo.put("Planta de Proceso y Calidad", List.of(
                "Operario de Proceso", "Técnico de Calidad", "Supervisor de Producción",
                "Jefe de Turno", "Encargado de Inocuidad"));
        catalogo.put("Piscicultura y Alevinaje", List.of(
                "Operario de Piscicultura", "Técnico en Acuicultura", "Jefe de Piscicultura",
                "Supervisor de Producción Piscícola", "Biólogo Marino"));
        catalogo.put("Mantenimiento e Ingeniería", List.of(
                "Técnico de Mantenimiento", "Mecánico Industrial", "Electricista Industrial",
                "Ingeniero de Mantenimiento", "Supervisor de Mantención"));
        catalogo.put("Administración, Finanzas y Personas", List.of(
                "Analista de Personas", "Analista Contable", "Administrativo de Operaciones",
                "Encargado de Compras", "Jefe de Finanzas"));
        catalogo.put("Sostenibilidad y Medio Ambiente", List.of(
                "Analista Ambiental", "Encargado de Sostenibilidad", "Técnico Ambiental",
                "Profesional de Cumplimiento Ambiental"));
        CARGOS_POR_FAMILIA = Collections.unmodifiableMap(catalogo);
    }

    public Map<String, List<String>> listar() {
        return CARGOS_POR_FAMILIA;
    }

    public void validar(String familia, String cargo) {
        List<String> cargos = CARGOS_POR_FAMILIA.get(familia);
        if (cargos == null || !cargos.contains(cargo)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Selecciona una familia y un cargo disponibles en el catálogo.");
        }
    }

    public boolean contiene(String familia, String cargo) {
        List<String> cargos = CARGOS_POR_FAMILIA.get(familia);
        return cargos != null && cargos.contains(cargo);
    }
}
