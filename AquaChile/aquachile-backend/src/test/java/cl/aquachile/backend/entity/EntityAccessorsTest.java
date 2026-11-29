package cl.aquachile.backend.entity;

import java.beans.Introspector;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EntityAccessorsTest {

    @Test
    void entidadesPermitenGuardarYLeerSusCampos() throws Exception {
        List<Class<?>> entities = List.of(Candidato.class, Responsable.class, Rol.class,
                SolicitudEvaluacion.class, Evaluacion.class, LogEstadoSolicitud.class,
                OfertaLaboral.class, PostulacionPublica.class);

        for (Class<?> type : entities) {
            Object entity = type.getDeclaredConstructor().newInstance();
            for (var property : Introspector.getBeanInfo(type, Object.class).getPropertyDescriptors()) {
                if (property.getReadMethod() == null || property.getWriteMethod() == null) continue;
                Object value = sample(property.getPropertyType());
                property.getWriteMethod().invoke(entity, value);
                assertEquals(value, property.getReadMethod().invoke(entity),
                        type.getSimpleName() + "." + property.getName());
            }
        }
    }

    private Object sample(Class<?> type) {
        if (type == String.class) return "dato de prueba";
        if (type == Long.class) return 23L;
        if (type == Integer.class) return 2;
        if (type == Boolean.class || type == boolean.class) return true;
        if (type == LocalDate.class) return LocalDate.of(2026, 11, 29);
        if (type == OffsetDateTime.class) return OffsetDateTime.parse("2026-11-29T10:00:00Z");
        if (type == BigDecimal.class) return new BigDecimal("5.5");
        if (type == Map.class) return Map.of("resultado", "ok");
        if (type == Candidato.class) return new Candidato();
        if (type == Responsable.class) return new Responsable();
        if (type == Rol.class) return new Rol();
        if (type == SolicitudEvaluacion.class) return new SolicitudEvaluacion();
        if (type == OfertaLaboral.class) return new OfertaLaboral();
        fail("Falta agregar un valor de prueba para " + type.getName());
        return null;
    }
}
