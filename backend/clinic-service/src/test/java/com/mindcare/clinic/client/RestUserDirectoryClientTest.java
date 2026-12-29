package com.mindcare.clinic.client;

import com.mindcare.clinic.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RestUserDirectoryClientTest {

    @Test
    void unavailableUserServiceReturnsServiceUnavailable() {
        UserServiceProperties properties = new UserServiceProperties();
        properties.setBaseUrl("http://127.0.0.1:59993");
        RestUserDirectoryClient client = new RestUserDirectoryClient(RestClient.builder().build(), properties);

        ApiException exception = assertThrows(ApiException.class, () -> client.getUser(8L, "token"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
        assertEquals("User Service unavailable", exception.getTitle());
    }
}
