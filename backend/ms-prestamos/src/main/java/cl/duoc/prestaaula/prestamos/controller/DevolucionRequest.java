package cl.duoc.prestaaula.prestamos.controller;

public record DevolucionRequest(
    String estadoAlDevolver,
    String observaciones,
    String rutaFotoEvidencia,
    Long encargadoRecibioId
) {
}
