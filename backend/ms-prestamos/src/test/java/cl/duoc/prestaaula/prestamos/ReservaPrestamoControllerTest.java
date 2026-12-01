package cl.duoc.prestaaula.prestamos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:prestamos_test;DB_CLOSE_DELAY=-1"
})
class ReservaPrestamoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthAndSeededDataWork() throws Exception {
        mockMvc.perform(get("/api/prestamos/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("UP")))
            .andExpect(jsonPath("$.totalPrestamos", greaterThanOrEqualTo(4)));
    }

    @Test
    void reservaCrudAndConflictRuleWork() throws Exception {
        String payload = """
            {
              "equipoId": 10,
              "docenteId": 1,
              "curso": "1° Medio B",
              "fecha": "2026-12-15",
              "bloqueId": 2,
              "observaciones": "Prueba reserva"
            }
            """;

        String res = mockMvc.perform(post("/api/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.estado", is("ACTIVA")))
            .andReturn().getResponse().getContentAsString();

        String id = res.replaceAll(".*\"id\":(\\d+).*", "$1");

        // Segunda reserva para el mismo equipo/fecha/bloque debe fallar (409 Conflict)
        mockMvc.perform(post("/api/reservas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isConflict());

        // Cancelar reserva
        mockMvc.perform(patch("/api/reservas/" + id + "/cancelar"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado", is("CANCELADA")));

        // Eliminar reserva
        mockMvc.perform(delete("/api/reservas/" + id))
            .andExpect(status().isNoContent());
    }

    @Test
    void prestamoAndDevolucionLifecycleWorks() throws Exception {
        String createPrestamo = """
            {
              "equipoId": 14,
              "docenteId": 2,
              "curso": "2° Medio C",
              "observaciones": "Retiro cable HDMI"
            }
            """;

        String res = mockMvc.perform(post("/api/prestamos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createPrestamo))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();

        String id = res.replaceAll(".*\"id\":(\\d+).*", "$1");

        // Devolucion danada sin observacion debe fallar (400)
        mockMvc.perform(put("/api/prestamos/" + id + "/devolucion")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estadoAlDevolver\":\"DANADO\",\"observaciones\":\"\"}"))
            .andExpect(status().isBadRequest());

        // Devolucion correcta
        mockMvc.perform(put("/api/prestamos/" + id + "/devolucion")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estadoAlDevolver\":\"BUENO\",\"observaciones\":\"Sin novedades\",\"encargadoRecibioId\":3}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estadoAlDevolver", is("BUENO")));
    }
}
