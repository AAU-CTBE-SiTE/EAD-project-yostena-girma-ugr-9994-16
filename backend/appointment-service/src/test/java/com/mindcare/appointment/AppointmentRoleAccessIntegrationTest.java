package com.mindcare.appointment;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mindcare.appointment.client.ClinicDirectoryClient;
import com.mindcare.appointment.client.UserDirectoryClient;
import com.mindcare.appointment.dto.ClinicTimeSlotView;
import com.mindcare.appointment.dto.ConsultationFeeView;
import com.mindcare.appointment.dto.PsychiatristView;
import com.mindcare.appointment.dto.UserAccountView;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.crypto.SecretKey;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Date;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AppointmentRoleAccessIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UserDirectoryClient userDirectoryClient;

    @MockitoBean
    private ClinicDirectoryClient clinicDirectoryClient;

    private String patientToken;
    private String otherPatientToken;
    private String receptionistToken;
    private String psychiatristToken;
    private String adminToken;
    private LocalDate date;

    @BeforeEach
    void setUp() {
        date = LocalDate.now().plusDays(5);
        patientToken = token(2L, "hana@mindcare.local", List.of("PATIENT"));
        otherPatientToken = token(9L, "other@mindcare.local", List.of("PATIENT"));
        receptionistToken = token(4L, "marta@mindcare.local", List.of("RECEPTIONIST"));
        psychiatristToken = token(7L, "selam@mindcare.local", List.of("PSYCHIATRIST"));
        adminToken = token(1L, "admin@mindcare.local", List.of("ADMINISTRATOR"));
        when(userDirectoryClient.getCurrentUser(anyString())).thenReturn(
                new UserAccountView(2L, "hana@mindcare.local", "Hana", "Bekele", true, Set.of("PATIENT"))
        );
        when(clinicDirectoryClient.getPsychiatrist(1L)).thenReturn(new PsychiatristView(1L, 7L, "Selam", "Tadesse", true));
        when(clinicDirectoryClient.listSlots(anyLong(), any())).thenReturn(List.of(
                new ClinicTimeSlotView(1L, date, LocalTime.of(9, 0), LocalTime.of(10, 0), 60)
        ));
        when(clinicDirectoryClient.getCurrentFee(1L)).thenReturn(
                new ConsultationFeeView(1L, null, new BigDecimal("1500.00"), "ETB", 60, true)
        );
    }

    @Test
    void eachRoleCanAccessOnlyAuthorizedAppointmentFeatures() throws Exception {
        mockMvc.perform(get("/api/appointments"))
                .andExpect(status().isUnauthorized());

        MvcResult booked = mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + patientToken)
                        .content("""
                                {
                                  "psychiatristId": 1,
                                  "appointmentDate": "%s",
                                  "startTime": "09:00:00",
                                  "reason": "Role access check"
                                }
                                """.formatted(date)))
                .andExpect(status().isCreated())
                .andReturn();
        long appointmentId = objectMapper.readTree(booked.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + receptionistToken)
                        .content("""
                                {
                                  "psychiatristId": 1,
                                  "appointmentDate": "%s",
                                  "startTime": "09:00:00"
                                }
                                """.formatted(date)))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/appointments/walk-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + patientToken)
                        .content("""
                                {
                                  "patientId": 2,
                                  "psychiatristId": 1,
                                  "appointmentDate": "%s",
                                  "startTime": "09:00:00"
                                }
                                """.formatted(date)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/appointments/" + appointmentId)
                        .header("Authorization", "Bearer " + otherPatientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/appointments/" + appointmentId)
                        .header("Authorization", "Bearer " + psychiatristToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(appointmentId));

        mockMvc.perform(get("/api/appointments")
                        .header("Authorization", "Bearer " + psychiatristToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(appointmentId));

        mockMvc.perform(patch("/api/appointments/" + appointmentId + "/cancel")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + psychiatristToken)
                        .content("{\"reason\":\"Cannot cancel\"}"))
                .andExpect(status().isForbidden());

        MockMultipartFile file = new MockMultipartFile("file", "receipt.png", "image/png", "proof".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/payments")
                        .file(file)
                        .param("appointmentId", String.valueOf(appointmentId))
                        .header("Authorization", "Bearer " + psychiatristToken))
                .andExpect(status().isForbidden());

        MvcResult uploaded = mockMvc.perform(multipart("/api/payments")
                        .file(file)
                        .param("appointmentId", String.valueOf(appointmentId))
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isCreated())
                .andReturn();
        long paymentId = objectMapper.readTree(uploaded.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/payments")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/payments/" + paymentId)
                        .header("Authorization", "Bearer " + psychiatristToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/payments/" + paymentId + "/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + patientToken)
                        .content("{\"note\":\"Patient cannot verify\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/payments")
                        .param("status", "SUBMITTED")
                        .header("Authorization", "Bearer " + receptionistToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/appointments/" + appointmentId + "/confirm")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/appointments")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(appointmentId));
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
