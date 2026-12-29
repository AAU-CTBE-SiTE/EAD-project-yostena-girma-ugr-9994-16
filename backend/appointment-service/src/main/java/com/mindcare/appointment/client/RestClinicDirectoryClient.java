package com.mindcare.appointment.client;

import com.mindcare.appointment.dto.ClinicTimeSlotView;
import com.mindcare.appointment.dto.ConsultationFeeView;
import com.mindcare.appointment.dto.PsychiatristView;
import com.mindcare.appointment.exception.ApiException;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDate;
import java.util.List;

@Component
public class RestClinicDirectoryClient implements ClinicDirectoryClient {

    private final RestClient restClient;
    private final ClinicServiceProperties properties;

    public RestClinicDirectoryClient(RestClient clinicServiceRestClient, ClinicServiceProperties properties) {
        this.restClient = clinicServiceRestClient;
        this.properties = properties;
    }

    @Override
    public PsychiatristView getPsychiatrist(Long psychiatristId) {
        try {
            PsychiatristView psychiatrist = restClient.get()
                    .uri(properties.getBaseUrl() + "/api/psychiatrists/{id}", psychiatristId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        if (response.getStatusCode() == HttpStatus.NOT_FOUND) {
                            throw new ApiException(HttpStatus.NOT_FOUND, "Psychiatrist not found", "No Clinic Service psychiatrist exists with id " + psychiatristId);
                        }
                        throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service rejected the psychiatrist lookup");
                    })
                    .body(PsychiatristView.class);
            if (psychiatrist == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service returned an empty psychiatrist response");
            }
            return psychiatrist;
        } catch (ApiException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service could not confirm the psychiatrist");
        } catch (ResourceAccessException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Clinic Service unavailable", "Appointment Service could not reach Clinic Service");
        }
    }

    @Override
    public List<ClinicTimeSlotView> listSlots(Long psychiatristId, LocalDate date) {
        try {
            List<ClinicTimeSlotView> slots = restClient.get()
                    .uri(properties.getBaseUrl() + "/api/availability/slots?psychiatristId={id}&date={date}", psychiatristId, date)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service rejected the slot lookup");
                    })
                    .body(new ParameterizedTypeReference<>() {
                    });
            return slots == null ? List.of() : slots;
        } catch (ApiException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service could not return available slots");
        } catch (ResourceAccessException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Clinic Service unavailable", "Appointment Service could not reach Clinic Service");
        }
    }

    @Override
    public ConsultationFeeView getCurrentFee(Long psychiatristId) {
        try {
            ConsultationFeeView fee = restClient.get()
                    .uri(properties.getBaseUrl() + "/api/clinic/fees/current?psychiatristId={id}", psychiatristId)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, (request, response) -> {
                        throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service rejected the fee lookup");
                    })
                    .body(ConsultationFeeView.class);
            if (fee == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service returned an empty fee response");
            }
            return fee;
        } catch (ApiException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Clinic Service error", "Clinic Service could not return the consultation fee");
        } catch (ResourceAccessException exception) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Clinic Service unavailable", "Appointment Service could not reach Clinic Service");
        }
    }
}
