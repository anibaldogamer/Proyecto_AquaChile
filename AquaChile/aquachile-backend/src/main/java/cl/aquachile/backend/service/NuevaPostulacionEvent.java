package cl.aquachile.backend.service;

import java.time.OffsetDateTime;

public record NuevaPostulacionEvent(
        Long idPostulacion,
        String nombreCandidato,
        String familiaCargo,
        String cargo,
        OffsetDateTime fechaPostulacion) {
}
