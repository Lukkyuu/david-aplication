package cl.duoc.prestaaula.equipos.repository;

import cl.duoc.prestaaula.equipos.model.Equipo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EquipoRepository extends JpaRepository<Equipo, Long> {
    Optional<Equipo> findByCodigoInternoIgnoreCase(String codigoInterno);
    boolean existsByCodigoInternoIgnoreCase(String codigoInterno);
    List<Equipo> findByEstadoIgnoreCase(String estado);
    List<Equipo> findByTipoIgnoreCase(String tipo);
}
