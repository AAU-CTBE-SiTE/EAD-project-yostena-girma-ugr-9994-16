package com.mindcare.appointment.client;

import com.mindcare.appointment.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RestUserDirectoryClientTest {

    @Test
    void unavailableUserServiceReturnsServiceUnavailable() {
        UserServiceProperties properties = new UserServiceProperties();
        properties.setBaseUrl("http://127.0.0.1:59992");
        RestUserDirectoryClient client = new RestUserDirectoryClient(RestClient.builder().build(), properties);

        ApiException exception = assertThrows(ApiException.class, () -> client.getCurrentUser("token"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        assertEquals("User Service unavailable", exception.getTitle());
    }
}
