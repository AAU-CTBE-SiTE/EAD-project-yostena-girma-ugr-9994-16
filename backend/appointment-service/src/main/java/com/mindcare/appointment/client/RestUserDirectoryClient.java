package com.mindcare.appointment.client;

import com.mindcare.appointment.dto.UserAccountView;
import com.mindcare.appointment.exception.ApiException;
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
    public UserAccountView getCurrentUser(String bearerToken) {
        return get(properties.getBaseUrl() + "/api/users/me", bearerToken, null);
    }

    @Override
    public UserAccountView getUser(Long userId, String bearerToken) {
        return get(properties.getBaseUrl() + "/api/users/{id}", bearerToken, userId);
    }

    private UserAccountView get(String uri, String bearerToken, Long userId) {
        try {
            RestClient.RequestHeadersSpec<?> spec = userId == null
                    ? restClient.get().uri(uri)
                    : restClient.get().uri(uri, userId);
            UserAccountView user = spec
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode() == HttpStatus.NOT_FOUND) {
                            throw new ApiException(HttpStatus.NOT_FOUND, "User not found", "No User Service account exists for this request");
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
            throw new ApiException(HttpStatus.BAD_GATEWAY, "User Service error", "User Service could not confirm the account");
        } catch (ResourceAccessException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "User Service unavailable", "Appointment Service could not reach User Service");
        }
    }
}
