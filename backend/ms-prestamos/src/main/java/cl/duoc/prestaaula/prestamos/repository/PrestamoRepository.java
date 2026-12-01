package cl.duoc.prestaaula.prestamos.repository;

import cl.duoc.prestaaula.prestamos.model.Prestamo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PrestamoRepository extends JpaRepository<Prestamo, Long> {
    List<Prestamo> findByFechaHoraDevolucionIsNullOrderByFechaHoraRetiroDesc();
    List<Prestamo> findByEquipoIdOrderByFechaHoraRetiroDesc(Long equipoId);
    List<Prestamo> findByDocenteIdAndFechaHoraDevolucionIsNull(Long docenteId);
    boolean existsByEquipoIdAndFechaHoraDevolucionIsNull(Long equipoId);
}
