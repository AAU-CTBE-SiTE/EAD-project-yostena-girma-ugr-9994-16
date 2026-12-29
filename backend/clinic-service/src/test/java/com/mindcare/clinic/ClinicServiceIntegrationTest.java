package com.mindcare.clinic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mindcare.clinic.client.UserDirectoryClient;
import com.mindcare.clinic.dto.UserAccountView;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class ClinicServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserDirectoryClient userDirectoryClient;

    private String adminToken;
    private String psychiatristToken;
    private String patientToken;

    @BeforeEach
    void setUp() {
        adminToken = token(1L, "admin@mindcare.local", List.of("ADMINISTRATOR"));
        psychiatristToken = token(8L, "doctor@mindcare.local", List.of("PSYCHIATRIST"));
        patientToken = token(2L, "patient@mindcare.local", List.of("PATIENT"));
        when(userDirectoryClient.getUser(anyLong(), anyString())).thenReturn(
                new UserAccountView(8L, "doctor@mindcare.local", "Selam", "Tadesse", true, Set.of("PSYCHIATRIST"))
        );
    }

    @Test
    void manageClinicPsychiatristAndAvailability() throws Exception {
        mockMvc.perform(get("/api/clinic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("MindCare Psychiatric Clinic"));

        mockMvc.perform(get("/api/clinic/fees/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(60));

        MvcResult specializations = mockMvc.perform(get("/api/clinic/specializations"))
                .andExpect(status().isOk())
                .andReturn();
        long specializationId = objectMapper.readTree(specializations.getResponse().getContentAsString()).get(0).get("id").asLong();

        mockMvc.perform(post("/api/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + patientToken)
                        .content("""
                                {
                                  "psychiatristId": 1,
                                  "availableDate": "%s",
                                  "startTime": "09:00:00",
                                  "endTime": "12:00:00"
                                }
                                """.formatted(LocalDate.now().plusDays(2))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/psychiatrists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + patientToken)
                        .content("""
                                {
                                  "userId": 8,
                                  "firstName": "Selam",
                                  "lastName": "Tadesse",
                                  "licenseNumber": "PSY-300",
                                  "specializationIds": [%d]
                                }
                                """.formatted(specializationId)))
                .andExpect(status().isForbidden());

        MvcResult created = mockMvc.perform(post("/api/psychiatrists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content("""
                                {
                                  "userId": 8,
                                  "firstName": "Selam",
                                  "lastName": "Tadesse",
                                  "licenseNumber": "PSY-300",
                                  "bio": "Adult psychiatrist",
                                  "specializationIds": [%d]
                                }
                                """.formatted(specializationId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(8))
                .andReturn();

        long psychiatristId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        LocalDate date = LocalDate.now().plusDays(2);

        mockMvc.perform(post("/api/availability")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + psychiatristToken)
                        .content("""
                                {
                                  "availableDate": "%s",
                                  "startTime": "09:00:00",
                                  "endTime": "12:00:00"
                                }
                                """.formatted(date)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.psychiatristId").value(psychiatristId));

        MvcResult slots = mockMvc.perform(get("/api/availability/slots")
                        .param("psychiatristId", String.valueOf(psychiatristId))
                        .param("date", date.toString()))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode slotJson = objectMapper.readTree(slots.getResponse().getContentAsString());
        if (slotJson.size() != 3) {
            throw new AssertionError("Expected 3 one-hour slots, got " + slotJson.size());
        }

        mockMvc.perform(get("/api/psychiatrists")
                        .param("name", "Selam")
                        .param("specializationId", String.valueOf(specializationId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].lastName").value("Tadesse"));
    }

    private String token(Long userId, String email, List<String> roles) {
        SecretKey key = Keys.hmacShaKeyFor("test-only-mindcare-jwt-secret-key-32bytes".getBytes(StandardCharsets.UTF_8));
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(email)
                .claim("uid", userId)
                .claim("roles", roles)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(3600)))
                .signWith(key)
                .compact();
    }
}
