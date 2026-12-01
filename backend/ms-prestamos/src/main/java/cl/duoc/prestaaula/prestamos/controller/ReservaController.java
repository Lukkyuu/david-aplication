package cl.duoc.prestaaula.prestamos.controller;

import cl.duoc.prestaaula.prestamos.model.Reserva;
import cl.duoc.prestaaula.prestamos.service.GestionCraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reservas")
@CrossOrigin(origins = "*")
public class ReservaController {

    private final GestionCraService service;

    public ReservaController(GestionCraService service) {
        this.service = service;
    }

    @GetMapping
    public List<Reserva> listar(
        @RequestParam(required = false) Long docenteId,
        @RequestParam(required = false) String fecha
    ) {
        return service.listarReservas(docenteId, fecha);
    }

    @GetMapping("/{id}")
    public Reserva obtener(@PathVariable Long id) {
        return service.obtenerReserva(id);
    }

    @PostMapping
    public ResponseEntity<Reserva> crear(@Valid @RequestBody Reserva body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.crearReserva(body));
    }

    @PutMapping("/{id}")
    public Reserva actualizar(@PathVariable Long id, @Valid @RequestBody Reserva body) {
        return service.actualizarReserva(id, body);
    }

    @PatchMapping("/{id}/cancelar")
    public Reserva cancelar(@PathVariable Long id) {
        return service.cancelarReserva(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminarReserva(id);
        return ResponseEntity.noContent().build();
    }
}
