package cl.duoc.prestaaula.prestamos.config;

import cl.duoc.prestaaula.prestamos.model.Prestamo;
import cl.duoc.prestaaula.prestamos.model.Reserva;
import cl.duoc.prestaaula.prestamos.repository.PrestamoRepository;
import cl.duoc.prestaaula.prestamos.repository.ReservaRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDate;
import java.util.List;

@Configuration
public class PrestamoDataInitializer {

    @Bean
    CommandLineRunner seedPrestamosYReservas(ReservaRepository reservaRepo, PrestamoRepository prestamoRepo) {
        return args -> {
            if (reservaRepo.count() == 0) {
                reservaRepo.save(new Reserva(
                    6L, 1L, "3° Medio B", LocalDate.now().toString(), 4L,
                    "ACTIVA", "Proyector para clase de Historia."
                ));
            }
            if (prestamoRepo.count() == 0) {
                long now = System.currentTimeMillis();
                long oneHourAgo = now - 3_600_000L;
                long oneDayAgo = now - 86_400_000L;
                prestamoRepo.saveAll(List.of(
                    new Prestamo(5L, 1L, null, "2° Medio A", oneDayAgo - 7_200_000L, oneDayAgo, "DANADO", "El teclado sufrió caída accidental; teclas trabadas.", null, 3L),
                    new Prestamo(1L, 2L, null, "4° Medio B", oneDayAgo - 10_000_000L, oneDayAgo - 6_000_000L, "BUENO", "Devuelto completo y en orden.", null, 3L),
                    new Prestamo(3L, 1L, null, "3° Medio B", oneHourAgo, null, null, "Préstamo en curso para clase de Ciencias.", null, null),
                    new Prestamo(7L, 2L, null, "1° Medio A", oneHourAgo, null, null, "Préstamo en curso para presentación.", null, null)
                ));
            }
        };
    }
}
