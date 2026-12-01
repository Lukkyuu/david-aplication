package cl.duoc.prestaaula.prestamos.service;

import cl.duoc.prestaaula.prestamos.model.Prestamo;
import cl.duoc.prestaaula.prestamos.model.Reserva;
import cl.duoc.prestaaula.prestamos.repository.PrestamoRepository;
import cl.duoc.prestaaula.prestamos.repository.ReservaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class GestionCraService {

    private final ReservaRepository reservaRepository;
    private final PrestamoRepository prestamoRepository;

    public GestionCraService(ReservaRepository reservaRepository, PrestamoRepository prestamoRepository) {
        this.reservaRepository = reservaRepository;
        this.prestamoRepository = prestamoRepository;
    }

    public List<Reserva> listarReservas(Long docenteId, String fecha) {
        if (docenteId != null) {
            return reservaRepository.findByDocenteIdOrderByFechaDesc(docenteId);
        }
        if (fecha != null && !fecha.isBlank()) {
            return reservaRepository.findByFechaAndEstado(fecha.trim(), "ACTIVA");
        }
        return reservaRepository.findAll();
    }

    public Reserva obtenerReserva(Long id) {
        return reservaRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Reserva no encontrada con ID " + id));
    }

    @Transactional
    public Reserva crearReserva(Reserva reserva) {
        if (reservaRepository.findFirstByEquipoIdAndFechaAndBloqueIdAndEstado(
                reserva.getEquipoId(), reserva.getFecha().trim(), reserva.getBloqueId(), "ACTIVA").isPresent()) {
            throw new IllegalStateException("Ya existe una reserva activa para este equipo en la misma fecha y bloque.");
        }
        long activasDocente = reservaRepository.countByDocenteIdAndFechaAndBloqueIdAndEstado(
            reserva.getDocenteId(), reserva.getFecha().trim(), reserva.getBloqueId(), "ACTIVA"
        );
        if (activasDocente >= 2) {
            throw new IllegalStateException("El docente alcanzó el límite de 2 reservas activas en el mismo bloque.");
        }
        reserva.setId(null);
        reserva.setCurso(reserva.getCurso().trim());
        reserva.setFecha(reserva.getFecha().trim());
        reserva.setEstado("ACTIVA");
        reserva.setFechaCreacion(System.currentTimeMillis());
        reserva.setObservaciones(reserva.getObservaciones() == null ? "" : reserva.getObservaciones().trim());
        return reservaRepository.save(reserva);
    }

    @Transactional
    public Reserva actualizarReserva(Long id, Reserva datos) {
        Reserva actual = obtenerReserva(id);
        actual.setCurso(datos.getCurso().trim());
        actual.setFecha(datos.getFecha().trim());
        actual.setBloqueId(datos.getBloqueId());
        if (datos.getEstado() != null && !datos.getEstado().isBlank()) {
            actual.setEstado(datos.getEstado().trim().toUpperCase());
        }
        actual.setObservaciones(datos.getObservaciones() == null ? "" : datos.getObservaciones().trim());
        return reservaRepository.save(actual);
    }

    @Transactional
    public Reserva cancelarReserva(Long id) {
        Reserva actual = obtenerReserva(id);
        if (!"ACTIVA".equalsIgnoreCase(actual.getEstado())) {
            throw new IllegalStateException("Solo se pueden cancelar reservas en estado ACTIVA.");
        }
        actual.setEstado("CANCELADA");
        return reservaRepository.save(actual);
    }

    public void eliminarReserva(Long id) {
        if (!reservaRepository.existsById(id)) {
            throw new NoSuchElementException("Reserva no encontrada con ID " + id);
        }
        reservaRepository.deleteById(id);
    }

    public List<Prestamo> listarPrestamos(Boolean activos, Long equipoId, Long docenteId) {
        if (Boolean.TRUE.equals(activos)) {
            if (docenteId != null) {
                return prestamoRepository.findByDocenteIdAndFechaHoraDevolucionIsNull(docenteId);
            }
            return prestamoRepository.findByFechaHoraDevolucionIsNullOrderByFechaHoraRetiroDesc();
        }
        if (equipoId != null) {
            return prestamoRepository.findByEquipoIdOrderByFechaHoraRetiroDesc(equipoId);
        }
        return prestamoRepository.findAll();
    }

    public Prestamo obtenerPrestamo(Long id) {
        return prestamoRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Préstamo no encontrado con ID " + id));
    }

    @Transactional
    public Prestamo registrarPrestamo(Prestamo prestamo) {
        if (prestamoRepository.existsByEquipoIdAndFechaHoraDevolucionIsNull(prestamo.getEquipoId())) {
            throw new IllegalStateException("El equipo ya tiene un préstamo activo sin devolver.");
        }
        prestamo.setId(null);
        prestamo.setCurso(prestamo.getCurso().trim());
        prestamo.setFechaHoraRetiro(System.currentTimeMillis());
        prestamo.setFechaHoraDevolucion(null);
        prestamo.setObservaciones(prestamo.getObservaciones() == null ? "" : prestamo.getObservaciones().trim());
        if (prestamo.getReservaId() != null && prestamo.getReservaId() > 0) {
            reservaRepository.findById(prestamo.getReservaId()).ifPresent(r -> {
                r.setEstado("RETIRADA");
                reservaRepository.save(r);
            });
        }
        return prestamoRepository.save(prestamo);
    }

    @Transactional
    public Prestamo registrarDevolucion(Long id, String estadoAlDevolver, String observaciones, String rutaFoto, Long encargadoId) {
        Prestamo actual = obtenerPrestamo(id);
        String estado = estadoAlDevolver == null ? "" : estadoAlDevolver.trim().toUpperCase();
        String obs = observaciones == null ? "" : observaciones.trim();
        if (("DANADO".equals(estado) || "INCOMPLETO".equals(estado)) && obs.isEmpty()) {
            throw new IllegalArgumentException("La observación es obligatoria cuando el equipo vuelve dañado o incompleto.");
        }
        actual.setFechaHoraDevolucion(System.currentTimeMillis());
        actual.setEstadoAlDevolver(estado.isEmpty() ? "BUENO" : estado);
        actual.setObservaciones(obs);
        actual.setRutaFotoEvidencia(rutaFoto);
        actual.setEncargadoRecibioId(encargadoId);
        return prestamoRepository.save(actual);
    }

    public void eliminarPrestamo(Long id) {
        if (!prestamoRepository.existsById(id)) {
            throw new NoSuchElementException("Préstamo no encontrado con ID " + id);
        }
        prestamoRepository.deleteById(id);
    }

    public long contarReservas() { return reservaRepository.count(); }
    public long contarPrestamos() { return prestamoRepository.count(); }
}
