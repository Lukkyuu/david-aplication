package cl.duoc.prestaaula.equipos.service;

import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;

@Service
public class EquipoService {

    private static final Set<String> ESTADOS_VALIDOS = Set.of(
        "DISPONIBLE", "PRESTADO", "EN_MANTENCION", "DE_BAJA"
    );

    private final EquipoRepository equipoRepository;

    public EquipoService(EquipoRepository equipoRepository) {
        this.equipoRepository = equipoRepository;
    }

    public List<Equipo> listar(String query, String tipo, String estado) {
        String cleanQuery = query == null ? "" : query.trim().toLowerCase();
        String cleanTipo = tipo == null ? "" : tipo.trim();
        String cleanEstado = estado == null ? "" : estado.trim();

        return equipoRepository.findAll().stream()
            .filter(e -> cleanTipo.isEmpty() || e.getTipo().equalsIgnoreCase(cleanTipo))
            .filter(e -> cleanEstado.isEmpty() || e.getEstado().equalsIgnoreCase(cleanEstado))
            .filter(e -> cleanQuery.isEmpty()
                || e.getCodigoInterno().toLowerCase().contains(cleanQuery)
                || e.getMarca().toLowerCase().contains(cleanQuery)
                || e.getModelo().toLowerCase().contains(cleanQuery)
                || e.getTipo().toLowerCase().contains(cleanQuery))
            .toList();
    }

    public Equipo obtenerPorId(Long id) {
        return equipoRepository.findById(id)
            .orElseThrow(() -> new NoSuchElementException("Equipo no encontrado con ID " + id));
    }

    public Equipo obtenerPorCodigo(String codigo) {
        return equipoRepository.findByCodigoInternoIgnoreCase(codigo.trim())
            .orElseThrow(() -> new NoSuchElementException("Equipo no encontrado con código " + codigo));
    }

    public Equipo crear(Equipo equipo) {
        String codigoNormalizado = equipo.getCodigoInterno().trim().toUpperCase();
        if (equipoRepository.existsByCodigoInternoIgnoreCase(codigoNormalizado)) {
            throw new IllegalStateException("Ya existe un equipo registrado con el código " + codigoNormalizado);
        }
        equipo.setId(null);
        equipo.setCodigoInterno(codigoNormalizado);
        equipo.setMarca(equipo.getMarca().trim());
        equipo.setModelo(equipo.getModelo().trim());
        equipo.setTipo(equipo.getTipo().trim().toUpperCase());
        equipo.setEstado(validarEstado(equipo.getEstado() == null ? "DISPONIBLE" : equipo.getEstado()));
        equipo.setObservaciones(equipo.getObservaciones() == null ? "" : equipo.getObservaciones().trim());
        return equipoRepository.save(equipo);
    }

    public Equipo actualizar(Long id, Equipo datos) {
        Equipo existente = obtenerPorId(id);
        String nuevoCodigo = datos.getCodigoInterno().trim().toUpperCase();
        if (!existente.getCodigoInterno().equalsIgnoreCase(nuevoCodigo)
            && equipoRepository.existsByCodigoInternoIgnoreCase(nuevoCodigo)) {
            throw new IllegalStateException("Ya existe otro equipo con el código " + nuevoCodigo);
        }
        existente.setTipo(datos.getTipo().trim().toUpperCase());
        existente.setMarca(datos.getMarca().trim());
        existente.setModelo(datos.getModelo().trim());
        existente.setCodigoInterno(nuevoCodigo);
        existente.setEstado(validarEstado(datos.getEstado()));
        existente.setObservaciones(datos.getObservaciones() == null ? "" : datos.getObservaciones().trim());
        existente.setFotoUri(datos.getFotoUri());
        return equipoRepository.save(existente);
    }

    public Equipo actualizarEstado(Long id, String nuevoEstado) {
        Equipo existente = obtenerPorId(id);
        existente.setEstado(validarEstado(nuevoEstado));
        return equipoRepository.save(existente);
    }

    public void eliminar(Long id) {
        if (!equipoRepository.existsById(id)) {
            throw new NoSuchElementException("Equipo no encontrado con ID " + id);
        }
        equipoRepository.deleteById(id);
    }

    public long contar() {
        return equipoRepository.count();
    }

    private String validarEstado(String estado) {
        String normalized = estado == null ? "" : estado.trim().toUpperCase();
        if (!ESTADOS_VALIDOS.contains(normalized)) {
            throw new IllegalArgumentException("Estado de equipo inválido: " + estado);
        }
        return normalized;
    }
}
