package cl.duoc.prestaaula.equipos;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:equipos_test;DB_CLOSE_DELAY=-1"
})
class EquipoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthAndSeededListWork() throws Exception {
        mockMvc.perform(get("/api/equipos/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status", is("UP")))
            .andExpect(jsonPath("$.totalEquipos", greaterThanOrEqualTo(16)));

        mockMvc.perform(get("/api/equipos"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()", greaterThanOrEqualTo(16)));
    }

    @Test
    void fullCrudLifecycleWorks() throws Exception {
        String createJson = """
            {
              "tipo": "NOTEBOOK",
              "marca": "Dell",
              "modelo": "Latitude 5440",
              "codigoInterno": "NB-999",
              "estado": "DISPONIBLE",
              "observaciones": "Equipo de prueba CRUD"
            }
            """;

        String response = mockMvc.perform(post("/api/equipos")
                .contentType(MediaType.APPLICATION_JSON)
                .content(createJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.codigoInterno", is("NB-999")))
            .andReturn().getResponse().getContentAsString();

        String idStr = response.replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(get("/api/equipos/codigo/NB-999"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.marca", is("Dell")));

        mockMvc.perform(patch("/api/equipos/" + idStr + "/estado")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"estado\":\"EN_MANTENCION\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.estado", is("EN_MANTENCION")));

        String updateJson = """
            {
              "tipo": "NOTEBOOK",
              "marca": "Dell",
              "modelo": "Latitude 5440 Pro",
              "codigoInterno": "NB-999",
              "estado": "DISPONIBLE",
              "observaciones": "Actualizado"
            }
            """;

        mockMvc.perform(put("/api/equipos/" + idStr)
                .contentType(MediaType.APPLICATION_JSON)
                .content(updateJson))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.modelo", is("Latitude 5440 Pro")));

        mockMvc.perform(delete("/api/equipos/" + idStr))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/equipos/" + idStr))
            .andExpect(status().isNotFound());
    }
}
