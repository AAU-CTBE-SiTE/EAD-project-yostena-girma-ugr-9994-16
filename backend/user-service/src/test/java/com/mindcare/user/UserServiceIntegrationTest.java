package com.mindcare.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mindcare.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasItem;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Test
    void registerLoginAndManageAccounts() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Hana",
                                  "lastName": "Bekele",
                                  "email": "hana@mindcare.local",
                                  "password": "Password1",
                                  "phoneNumber": "0911000000"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("hana@mindcare.local"))
                .andExpect(jsonPath("$.roles", hasItem("PATIENT")))
                .andExpect(jsonPath("$.password").doesNotExist());

        String storedHash = userRepository.findByEmailIgnoreCase("hana@mindcare.local").orElseThrow().getPasswordHash();
        assertTrue(storedHash.startsWith("$2"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "firstName": "Hana",
                                  "lastName": "Bekele",
                                  "email": "hana@mindcare.local",
                                  "password": "short"
                                }
                                """))
                .andExpect(status().isBadRequest());

        MvcResult patientLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "hana@mindcare.local",
                                  "password": "Password1"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("hana@mindcare.local"))
                .andReturn();

        String patientToken = objectMapper.readTree(patientLogin.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(get("/api/users")
                        .header("Authorization", "Bearer " + patientToken))
                .andExpect(status().isForbidden());

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "admin@mindcare.local",
                                  "password": "AdminPass123!"
                                }
                                """))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString()).get("accessToken").asText();

        mockMvc.perform(get("/api/users")
                        .param("email", "hana")
                        .param("role", "PATIENT")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("hana@mindcare.local"));

        MvcResult created = mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content("""
                                {
                                  "firstName": "Marta",
                                  "lastName": "Ali",
                                  "email": "marta@mindcare.local",
                                  "password": "StaffPass1",
                                  "role": "RECEPTIONIST"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles", hasItem("RECEPTIONIST")))
                .andReturn();

        JsonNode createdUser = objectMapper.readTree(created.getResponse().getContentAsString());
        long staffId = createdUser.get("id").asLong();

        mockMvc.perform(put("/api/users/" + staffId + "/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content("""
                                { "roles": ["RECEPTIONIST", "PSYCHIATRIST"] }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(2));

        mockMvc.perform(patch("/api/users/" + staffId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer " + adminToken)
                        .content("""
                                { "active": false }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "email": "marta@mindcare.local",
                                  "password": "StaffPass1"
                                }
                                """))
                .andExpect(status().isForbidden());
    }
}
