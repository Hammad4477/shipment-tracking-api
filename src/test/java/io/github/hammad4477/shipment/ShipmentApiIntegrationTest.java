package io.github.hammad4477.shipment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.hammad4477.shipment.auth.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Runs the whole application against a real PostgreSQL in Docker
 * (Testcontainers) and drives it over HTTP with real JWTs.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class ShipmentApiIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    @Autowired
    UserRepository users;

    private String registerAndLogin(String fullName) throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"secret-pass-1","fullName":"%s"}""".formatted(email, fullName)))
                .andExpect(status().isCreated());
        return login(email, "secret-pass-1");
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"email":"%s","password":"%s"}""".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return "Bearer " + json.readTree(body).get("accessToken").asText();
    }

    private String adminToken() throws Exception {
        return login("admin@shiptrack.local", "Admin12345!");
    }

    private String agentToken() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
                {"email":"%s","password":"secret-pass-1","fullName":"Courier"}""".formatted(email)));
        Long id = users.findByEmailIgnoreCase(email).orElseThrow().getId();
        mvc.perform(put("/api/admin/users/{id}/role", id).header("Authorization", adminToken())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"role\":\"AGENT\"}"))
                .andExpect(status().isOk());
        return login(email, "secret-pass-1");
    }

    private ResultActions createShipment(String token) throws Exception {
        return mvc.perform(post("/api/shipments").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"recipientName":"Ayesha Khan","recipientPhone":"+92 300 1234567",
                         "originCity":"Karachi","destinationCity":"Lahore","weightKg":2.5}"""));
    }

    private String trackingNumberOf(ResultActions result) throws Exception {
        JsonNode node = json.readTree(result.andReturn().getResponse().getContentAsString());
        return node.get("trackingNumber").asText();
    }

    @Test
    void fullShipmentJourney() throws Exception {
        String customer = registerAndLogin("Ali Raza");
        String agent = agentToken();

        String tn = trackingNumberOf(createShipment(customer)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED")));

        for (String step : new String[]{"PICKED_UP", "IN_TRANSIT", "OUT_FOR_DELIVERY", "DELIVERED"}) {
            mvc.perform(post("/api/shipments/{tn}/events", tn).header("Authorization", agent)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"status\":\"%s\",\"location\":\"Lahore\"}".formatted(step)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value(step));
        }

        // Public tracking works without a token and hides personal data
        mvc.perform(get("/api/track/{tn}", tn))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"))
                .andExpect(jsonPath("$.events", hasSize(5)))
                .andExpect(jsonPath("$.recipientPhone").doesNotExist());

        // The aspect wrote audit entries for the creation and each status change
        mvc.perform(get("/api/admin/audit").param("action", "SHIPMENT_STATUS_CHANGED")
                        .header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].target", hasItem(tn + " -> DELIVERED")));
    }

    @Test
    void invalidTransitionReturns409() throws Exception {
        String customer = registerAndLogin("Sara");
        String tn = trackingNumberOf(createShipment(customer));

        mvc.perform(post("/api/shipments/{tn}/events", tn).header("Authorization", agentToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DELIVERED\",\"location\":\"Lahore\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void customersCannotSeeOrRecordOthersShipments() throws Exception {
        String owner = registerAndLogin("Owner");
        String stranger = registerAndLogin("Stranger");
        String tn = trackingNumberOf(createShipment(owner));

        mvc.perform(get("/api/shipments/{tn}", tn).header("Authorization", stranger))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/shipments/{tn}/events", tn).header("Authorization", owner)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PICKED_UP\",\"location\":\"Karachi\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/shipments").header("Authorization", stranger))
                .andExpect(jsonPath("$.content", hasSize(0)));
    }

    @Test
    void ownerCanCancelOnlyBeforePickup() throws Exception {
        String owner = registerAndLogin("Owner");
        String tn = trackingNumberOf(createShipment(owner));

        mvc.perform(post("/api/shipments/{tn}/cancel", tn).header("Authorization", owner))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        mvc.perform(post("/api/shipments/{tn}/cancel", tn).header("Authorization", owner))
                .andExpect(status().isConflict());
    }

    @Test
    void securityAndValidationErrors() throws Exception {
        mvc.perform(get("/api/shipments")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/shipments").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@shiptrack.local\",\"password\":\"wrong\"}"))
                .andExpect(status().isUnauthorized());

        String customer = registerAndLogin("Validator");
        mvc.perform(post("/api/shipments").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"recipientName\":\"\",\"recipientPhone\":\"abc\",\"weightKg\":0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.recipientPhone").value("must be a valid phone number"));
        mvc.perform(get("/api/admin/audit").header("Authorization", customer))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/track/SHP-NOPE0000")).andExpect(status().isNotFound());
    }

    @Test
    void duplicateRegistrationReturns409() throws Exception {
        String body = "{\"email\":\"dup@example.com\",\"password\":\"secret-pass-1\",\"fullName\":\"Dup\"}";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void staffCanFilterByStatusAndCity() throws Exception {
        String customer = registerAndLogin("Filter");
        createShipment(customer);

        mvc.perform(get("/api/shipments").param("status", "CREATED").param("destinationCity", "lahore")
                        .header("Authorization", adminToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].destinationCity").value("Lahore"));
    }
}
