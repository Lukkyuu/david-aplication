package cl.duoc.prestaaula.equipos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;

@Entity
@Table(name = "equipos")
public class Equipo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El tipo de equipo es obligatorio")
    @Column(nullable = false)
    private String tipo; // NOTEBOOK, PROYECTOR, TABLET, CABLE_HDMI, OTRO

    @NotBlank(message = "La marca es obligatoria")
    @Column(nullable = false)
    private String marca;

    @NotBlank(message = "El modelo es obligatorio")
    @Column(nullable = false)
    private String modelo;

    @NotBlank(message = "El código interno es obligatorio")
    @Column(name = "codigo_interno", nullable = false, unique = true)
    private String codigoInterno;

    @NotBlank(message = "El estado es obligatorio")
    @Column(nullable = false)
    private String estado = "DISPONIBLE"; // DISPONIBLE, PRESTADO, EN_MANTENCION, DE_BAJA

    @Column(length = 500)
    private String observaciones = "";

    @Column(name = "foto_uri", length = 500)
    private String fotoUri;

    public Equipo() {
    }

    public Equipo(String tipo, String marca, String modelo, String codigoInterno, String estado, String observaciones, String fotoUri) {
        this.tipo = tipo;
        this.marca = marca;
        this.modelo = modelo;
        this.codigoInterno = codigoInterno;
        this.estado = estado != null ? estado : "DISPONIBLE";
        this.observaciones = observaciones != null ? observaciones : "";
        this.fotoUri = fotoUri;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTipo() { return tipo; }
    public void setTipo(String tipo) { this.tipo = tipo; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getModelo() { return modelo; }
    public void setModelo(String modelo) { this.modelo = modelo; }

    public String getCodigoInterno() { return codigoInterno; }
    public void setCodigoInterno(String codigoInterno) { this.codigoInterno = codigoInterno; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }

    public String getObservaciones() { return observaciones; }
    public void setObservaciones(String observaciones) { this.observaciones = observaciones; }

    public String getFotoUri() { return fotoUri; }
    public void setFotoUri(String fotoUri) { this.fotoUri = fotoUri; }
}
