package cl.aquachile.backend.repository;

import cl.aquachile.backend.entity.OfertaLaboral;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfertaLaboralRepository extends JpaRepository<OfertaLaboral, Long> {
    List<OfertaLaboral> findAllByOrderByFechaPublicacionDescIdOfertaDesc();
    List<OfertaLaboral> findAllByPublicadaTrueOrderByFechaPublicacionDescIdOfertaDesc();
}
