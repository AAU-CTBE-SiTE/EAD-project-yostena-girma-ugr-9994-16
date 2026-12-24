package com.mindcare.clinic.client;

import com.mindcare.clinic.dto.UserAccountView;
import com.mindcare.clinic.exception.ApiException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

@Component
public class RestUserDirectoryClient implements UserDirectoryClient {

    private final RestClient restClient;
    private final UserServiceProperties properties;

    public RestUserDirectoryClient(RestClient userServiceRestClient, UserServiceProperties properties) {
        this.restClient = userServiceRestClient;
        this.properties = properties;
    }

    @Override
    public UserAccountView getUser(Long userId, String bearerToken) {
        try {
            UserAccountView user = restClient.get()
                    .uri(properties.getBaseUrl() + "/api/users/{id}", userId)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode() == HttpStatus.NOT_FOUND) {
                            throw new ApiException(HttpStatus.NOT_FOUND, "User not found", "No User Service account exists with id " + userId);
                        }
                        throw new ApiException(HttpStatus.BAD_GATEWAY, "User Service error", "User Service rejected the account lookup");
                    })
                    .body(UserAccountView.class);
            if (user == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "User Service error", "User Service returned an empty account response");
            }
            return user;
        } catch (ApiException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "User Service error", "User Service could not confirm the psychiatrist account");
        } catch (ResourceAccessException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "User Service unavailable", "Clinic Service could not reach User Service");
        }
    }
}
