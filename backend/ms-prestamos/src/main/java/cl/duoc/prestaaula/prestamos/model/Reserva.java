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
@Table(name = "reservas")
public class Reserva {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "El equipoId es obligatorio")
    @Column(name = "equipo_id", nullable = false)
    private Long equipoId;

    @NotNull(message = "El docenteId es obligatorio")
    @Column(name = "docente_id", nullable = false)
    private Long docenteId;

    @NotBlank(message = "El curso es obligatorio")
    @Column(nullable = false)
    private String curso;

    @NotBlank(message = "La fecha es obligatoria (YYYY-MM-DD)")
    @Column(nullable = false)
    private String fecha;

    @NotNull(message = "El bloqueId es obligatorio")
    @Column(name = "bloque_id", nullable = false)
    private Long bloqueId;

    @Column(nullable = false)
    private String estado = "ACTIVA"; // ACTIVA, RETIRADA, CANCELADA, VENCIDA

    @Column(name = "fecha_creacion", nullable = false)
    private Long fechaCreacion = System.currentTimeMillis();

    @Column(length = 500)
    private String observaciones = "";

    public Reserva() {
    }

    public Reserva(Long equipoId, Long docenteId, String curso, String fecha, Long bloqueId, String estado, String observaciones) {
        this.equipoId = equipoId;
        this.docenteId = docenteId;
        this.curso = curso;
        this.fecha = fecha;
        this.bloqueId = bloqueId;
        this.estado = estado != null ? estado : "ACTIVA";
        this.fechaCreacion = System.currentTimeMillis();
        this.observaciones = observaciones != null ? observaciones : "";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEquipoId() { return equipoId; }
    public void setEquipoId(Long equipoId) { this.equipoId = equipoId; }

    public Long getDocenteId() { return docenteId; }
    public void setDocenteId(Long docenteId) { this.docenteId = docenteId; }

    public String getCurso() { return curso; }
    public void setCurso(String curso) { this.curso = curso; }

    public String getFecha() { return fecha; }
    public void setFecha(String fecha) { this.fecha = fecha; }

    public Long getBloqueId() { return bloqueId; }
    public void setBloqueId(Long bloqueId) { this.bloqueId = bloqueId; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public Long getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(Long fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }
}
