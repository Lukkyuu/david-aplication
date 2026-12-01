package cl.duoc.prestaaula.prestamos.repository;

import cl.duoc.prestaaula.prestamos.model.Reserva;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReservaRepository extends JpaRepository<Reserva, Long> {
    List<Reserva> findByDocenteIdOrderByFechaDesc(Long docenteId);
    List<Reserva> findByFechaAndEstado(String fecha, String estado);
    Optional<Reserva> findFirstByEquipoIdAndFechaAndBloqueIdAndEstado(Long equipoId, String fecha, Long bloqueId, String estado);
    long countByDocenteIdAndFechaAndBloqueIdAndEstado(Long docenteId, String fecha, Long bloqueId, String estado);
}
