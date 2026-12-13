package cl.aquachile.backend.repository;

import cl.aquachile.backend.entity.LogEstadoSolicitud;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface LogEstadoSolicitudRepository
        extends JpaRepository<LogEstadoSolicitud, Long> {
    @EntityGraph(attributePaths = "responsable")
    List<LogEstadoSolicitud> findBySolicitudIdSolicitudOrderByFechaCambioDesc(Long idSolicitud);

    @EntityGraph(attributePaths = {"solicitud", "responsable", "responsable.rol"})
    List<LogEstadoSolicitud> findAllByOrderByFechaCambioDesc();

    @EntityGraph(attributePaths = {"solicitud", "solicitud.candidato"})
    Optional<LogEstadoSolicitud> findWithContextByIdLogAndSolicitudIdSolicitud(Long idLog, Long idSolicitud);
}
