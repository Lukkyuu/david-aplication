package cl.duoc.prestaaula.prestamos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "prestamos")
public class Prestamo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El equipoId es obligatorio")
    @Column(name = "equipo_id", nullable = false)
    private Long equipoId;

    @NotNull(message = "El docenteId es obligatorio")
    @Column(name = "docente_id", nullable = false)
    private Long docenteId;

    @Column(name = "reserva_id")
    private Long reservaId;

    @NotBlank(message = "El curso es obligatorio")
    @Column(nullable = false)
    private String curso;

    @Column(name = "fecha_hora_retiro", nullable = false)
    private Long fechaHoraRetiro = System.currentTimeMillis();

    @Column(name = "fecha_hora_devolucion")
    private Long fechaHoraDevolucion;

    @Column(name = "estado_al_devolver")
    private String estadoAlDevolver; // BUENO, CON_OBSERVACIONES, DANADO, INCOMPLETO

    @Column(length = 500)
    private String observaciones = "";

    @Column(name = "ruta_foto_evidencia", length = 500)
    private String rutaFotoEvidencia;

    @Column(name = "encargado_recibio_id")
    private Long encargadoRecibioId;

    public Prestamo() {
    }

    public Prestamo(Long equipoId, Long docenteId, Long reservaId, String curso, Long fechaHoraRetiro, Long fechaHoraDevolucion, String estadoAlDevolver, String observaciones, String rutaFotoEvidencia, Long encargadoRecibioId) {
        this.equipoId = equipoId;
        this.docenteId = docenteId;
        this.reservaId = reservaId;
        this.curso = curso;
        this.fechaHoraRetiro = fechaHoraRetiro != null ? fechaHoraRetiro : System.currentTimeMillis();
        this.fechaHoraDevolucion = fechaHoraDevolucion;
        this.estadoAlDevolver = estadoAlDevolver;
        this.observaciones = observaciones != null ? observaciones : "";
        this.rutaFotoEvidencia = rutaFotoEvidencia;
        this.encargadoRecibioId = encargadoRecibioId;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEquipoId() { return equipoId; }
    public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }

    public Long getDocenteId() { return docenteId; }
    public void setDocenteId(Long docenteId) { this.docenteId = docenteId; }

    public Long getReservaId() { return reservaId; }
    public void setReservaId(Long reservaId) { this.reservaId = reservaId; }

    public String getCurso() { return curso; }
    public void setCurso(String curso) { this.curso = curso; }

    public Long getFechaHoraRetiro() { return fechaHoraRetiro; }
    public void setFechaHoraRetiro(Long fechaHoraRetiro) { this.fechaHoraRetiro = fechaHoraRetiro; }

    public Long getFechaHoraDevolucion() { return fechaHoraDevolucion; }
    public void setFechaHoraDevolucion(Long fechaHoraDevolucion) { this.fechaHoraDevolucion = fechaHoraDevolucion; }

    public String getEstadoAlDevolver() { return estadoAlDevolver; }
    public void setEstadoAlDevolver(String estadoAlDevolver) { this.estadoAlDevolver = estadoAlDevolver; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public String getRutaFotoEvidencia() { return rutaFotoEvidencia; }
    public void setRutaFotoEvidencia(String rutaFotoEvidencia) { this.rutaFotoEvidencia = rutaFotoEvidencia; }

    public Long getEncargadoRecibioId() { return encargadoRecibioId; }
    public void setEncargadoRecibioId(Long encargadoRecibioId) { this.encargadoRecibioId = encargadoRecibioId; }
}
