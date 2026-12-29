package com.mindcare.appointment;

import com.mindcare.appointment.client.ClinicDirectoryClient;
import com.mindcare.appointment.client.UserDirectoryClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class AppointmentServiceApplicationTests {

    @MockitoBean
    private UserDirectoryClient userDirectoryClient;

    @MockitoBean
    private ClinicDirectoryClient clinicDirectoryClient;

    @Test
    void contextLoads() {
    }
}
