package cl.duoc.prestaaula.prestamos.controller;

import cl.duoc.prestaaula.prestamos.model.Prestamo;
import cl.duoc.prestaaula.prestamos.service.GestionCraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/prestamos")
@CrossOrigin(origins = "*")
public class PrestamoController {

    private final GestionCraService service;

    public PrestamoController(GestionCraService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "service", "ms-prestamos",
            "status", "UP",
            "totalReservas", service.contarReservas(),
            "totalPrestamos", service.contarPrestamos()
        );
    }

    @GetMapping
    public List<Prestamo> listar(
        @RequestParam(required = false) Boolean activos,
        @RequestParam(required = false) Long equipoId,
        @RequestParam(required = false) Long docenteId
    ) {
        return service.listarPrestamos(activos, equipoId, docenteId);
    }

    @GetMapping("/{id}")
    public Prestamo obtener(@PathVariable Long id) {
        return service.obtenerPrestamo(id);
    }

    @PostMapping
    public ResponseEntity<Prestamo> registrar(@Valid @RequestBody Prestamo body) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.registrarPrestamo(body));
    }

    @PutMapping("/{id}/devolucion")
    public Prestamo devolver(@PathVariable Long id, @RequestBody DevolucionRequest req) {
        return service.registrarDevolucion(
            id,
            req.estadoAlDevolver(),
            req.observaciones(),
            req.rutaFotoEvidencia(),
            req.encargadoRecibioId()
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        service.eliminarPrestamo(id);
        return ResponseEntity.noContent().build();
    }
}
