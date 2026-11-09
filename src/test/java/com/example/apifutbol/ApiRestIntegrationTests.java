package com.example.apifutbol;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiRestIntegrationTests {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Test
    void todasLasTablasTienenOperacionesRestYRelacionesValidas() throws Exception {
        assertEquals(26, entityManager.getMetamodel().getEntities().size());
        JsonNode fixtures;
        try (var input = getClass().getResourceAsStream("/apiFixtures.json")) {
            fixtures = objectMapper.readTree(input);
        }
        Map<String, String> ids = new HashMap<>();
        List<String> deletePaths = new ArrayList<>();
        long idCarta = 0;

        for (JsonNode fixture : fixtures) {
            String table = fixture.get("table").asText();
            String route = fixture.get("route").asText();
            String body = sustituirIds(fixture.get("body").toString(), ids);
            JsonNode created = ejecutar(post(route).contentType(MediaType.APPLICATION_JSON).content(body), 201);
            if (table.equals("usuarios")) {
                assertFalse(created.has("passwordHash"));
                assertFalse(created.has("tokenRecuperacion"));
                idCarta = created.path("cartaFifa").path("idCarta").asLong();
                assertTrue(idCarta > 0);
                assertEquals(60, created.path("cartaFifa").path("mediaOvr").asInt());
            }
            if (!table.equals("usuario_roles") && !table.equals("tabla_posiciones_torneo")) {
                String id = created.get(fixture.get("idName").asText()).asText();
                assertNotEquals("null", id, table);
                ids.put(table, id);
                ids.put("self", id);
            }
            String recordPath = route + "/" + sustituirIds(fixture.get("path").asText(), ids);
            deletePaths.add(recordPath);
            String listPath = route + (fixture.get("listPath").asText().isEmpty() ? "" : "/" + sustituirIds(fixture.get("listPath").asText(), ids));
            JsonNode listed = ejecutar(get(listPath), 200);
            assertTrue(listed.isArray() ? !listed.isEmpty() : listed.path("totalElements").asInt() > 0, table);
            if (!table.equals("usuario_roles")) {
                ejecutar(get(recordPath), 200);
                ObjectNode updateBody = (ObjectNode) objectMapper.readTree(body);
                if (table.equals("tabla_posiciones_torneo")) {
                    assertEquals(3, created.get("diferenciaGoles").asInt());
                    updateBody.put("golesFavor", 7);
                }
                if (table.equals("notificaciones")) {
                    updateBody.put("leido", true);
                }
                JsonNode updated = ejecutar(put(recordPath).contentType(MediaType.APPLICATION_JSON).content(updateBody.toString()), 200);
                if (table.equals("tabla_posiciones_torneo")) {
                    assertEquals(5, updated.get("diferenciaGoles").asInt());
                    assertEquals(5, ejecutar(get(recordPath), 200).get("diferenciaGoles").asInt());
                }
                if (table.equals("notificaciones")) {
                    assertTrue(updated.get("leido").asBoolean());
                    assertTrue(ejecutar(get(recordPath), 200).get("leido").asBoolean());
                }
            }
            for (JsonNode filter : fixture.get("filters")) {
                JsonNode filtered = ejecutar(get(route + "/" + sustituirIds(filter.asText(), ids)), 200);
                assertTrue(filtered.path("totalElements").asInt() > 0, table + ": " + filter.asText());
            }
        }

        ejecutar(get("/cartas-fifa"), 200);
        ejecutar(get("/cartas-fifa/usuario/" + ids.get("usuarios")), 200);
        JsonNode carta = ejecutar(get("/cartas-fifa/" + idCarta), 200);
        ObjectNode cartaActualizada = (ObjectNode) carta;
        cartaActualizada.put("mediaOvr", 75);
        assertEquals(75, ejecutar(put("/cartas-fifa/" + idCarta)
                .contentType(MediaType.APPLICATION_JSON).content(cartaActualizada.toString()), 200).get("mediaOvr").asInt());

        // Delete dependents first, matching the SQL foreign key constraints.
        for (int i = deletePaths.size() - 1; i >= 0; i--) {
            ejecutar(delete(deletePaths.get(i)), 204);
        }
        ejecutar(delete("/cartas-fifa/" + idCarta), 204);
        assertEquals(0L, entityManager.createQuery("select count(c) from CartaFifa c", Long.class).getSingleResult());
        ObjectNode nuevaCarta = (ObjectNode) carta.deepCopy();
        nuevaCarta.remove("idCarta");
        nuevaCarta.set("usuario", objectMapper.createObjectNode().put("idUsuario", Long.parseLong(ids.get("usuarios"))));
        JsonNode cartaCreada = ejecutar(post("/cartas-fifa").contentType(MediaType.APPLICATION_JSON)
                .content(nuevaCarta.toString()), 201);
        assertTrue(cartaCreada.get("idCarta").asLong() > 0);
    }

    private String sustituirIds(String value, Map<String, String> ids) {
        // Longest keys first: equipo and equipoVisitante cannot partially replace each other.
        for (String key : ids.keySet().stream().sorted((a, b) -> Integer.compare(b.length(), a.length())).toList()) {
            value = value.replace("\"$" + key + "\"", ids.get(key));
            value = value.replace("$" + key, ids.get(key));
        }
        return value;
    }

    private JsonNode ejecutar(MockHttpServletRequestBuilder request, int expectedStatus) throws Exception {
        var result = mockMvc.perform(request).andReturn();
        if (result.getResponse().getStatus() != expectedStatus && result.getResolvedException() != null) {
            result.getResolvedException().printStackTrace();
        }
        assertEquals(expectedStatus, result.getResponse().getStatus(),
                result.getRequest().getMethod() + " " + result.getRequest().getRequestURI() + ": " + result.getResolvedException());
        entityManager.flush();
        entityManager.clear();
        String body = result.getResponse().getContentAsString();
        return body.isEmpty() ? objectMapper.nullNode() : objectMapper.readTree(body);
    }
}
