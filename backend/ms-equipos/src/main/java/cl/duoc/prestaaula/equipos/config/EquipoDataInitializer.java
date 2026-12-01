package cl.duoc.prestaaula.equipos.config;

import cl.duoc.prestaaula.equipos.model.Equipo;
import cl.duoc.prestaaula.equipos.repository.EquipoRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class EquipoDataInitializer {

    @Bean
    CommandLineRunner seedEquipos(EquipoRepository repository) {
        return args -> {
            if (repository.count() > 0) {
                return;
            }
            repository.saveAll(List.of(
                new Equipo("NOTEBOOK", "Lenovo", "ThinkPad E14 Gen 4", "NB-001", "DISPONIBLE", "Intel Core i5, 16GB RAM, cargador original.", null),
                new Equipo("NOTEBOOK", "Lenovo", "ThinkPad E14 Gen 4", "NB-002", "DISPONIBLE", "Intel Core i5, 16GB RAM, cargador original.", null),
                new Equipo("NOTEBOOK", "HP", "ProBook 440 G9", "NB-003", "PRESTADO", "Intel Core i5, 8GB RAM.", null),
                new Equipo("NOTEBOOK", "HP", "ProBook 440 G9", "NB-004", "DISPONIBLE", "Intel Core i5, 8GB RAM.", null),
                new Equipo("NOTEBOOK", "Asus", "ExpertBook B1", "NB-005", "EN_MANTENCION", "Teclado con teclas 'Enter' y 'Espacio' trabadas.", null),
                new Equipo("PROYECTOR", "Epson", "PowerLite X49", "PROY-001", "DISPONIBLE", "3600 Lúmenes, incluye control remoto y cable de poder.", null),
                new Equipo("PROYECTOR", "Epson", "PowerLite E20", "PROY-002", "PRESTADO", "3400 Lúmenes, cable HDMI incluido.", null),
                new Equipo("PROYECTOR", "ViewSonic", "PA503W", "PROY-003", "DISPONIBLE", "3800 Lúmenes WXGA alta definición.", null),
                new Equipo("PROYECTOR", "ViewSonic", "PA503W", "PROY-004", "DISPONIBLE", "3800 Lúmenes WXGA alta definición.", null),
                new Equipo("TABLET", "Samsung", "Galaxy Tab A9+", "TAB-001", "DISPONIBLE", "Pantalla 11'', 64GB, funda antichoque.", null),
                new Equipo("TABLET", "Samsung", "Galaxy Tab A9+", "TAB-002", "DISPONIBLE", "Pantalla 11'', 64GB, funda antichoque.", null),
                new Equipo("TABLET", "Apple", "iPad 9na Gen", "TAB-003", "DISPONIBLE", "Pantalla Retina 10.2'', funda de uso rudo.", null),
                new Equipo("TABLET", "Apple", "iPad 9na Gen", "TAB-004", "DISPONIBLE", "Pantalla Retina 10.2'', funda de uso rudo.", null),
                new Equipo("CABLE_HDMI", "Kramer", "HDMI 2.0 Blindado 2m", "HDMI-001", "DISPONIBLE", "Conectores dorados reforzados.", null),
                new Equipo("CABLE_HDMI", "Kramer", "HDMI 2.0 Blindado 5m", "HDMI-002", "DISPONIBLE", "Largo alcance para salas grandes.", null),
                new Equipo("OTRO", "Microlab", "Parlante Portátil 20W", "PARL-001", "DISPONIBLE", "Incluye micrófono inalámbrico y cargador USB-C.", null)
            ));
        };
    }
}
