package com.mindcare.appointment.client;

import com.mindcare.appointment.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RestClinicDirectoryClientTest {

    @Test
    void unavailableClinicServiceReturnsServiceUnavailable() {
        ClinicServiceProperties properties = new ClinicServiceProperties();
        properties.setBaseUrl("http://127.0.0.1:59991");
        RestClinicDirectoryClient client = new RestClinicDirectoryClient(RestClient.builder().build(), properties);

        ApiException exception = assertThrows(ApiException.class, () -> client.getPsychiatrist(1L));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        assertEquals("Clinic Service unavailable", exception.getTitle());
    }
}
