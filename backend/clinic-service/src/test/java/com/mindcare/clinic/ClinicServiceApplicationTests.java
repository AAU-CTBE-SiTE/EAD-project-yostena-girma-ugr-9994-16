package com.mindcare.clinic;

import com.mindcare.clinic.client.UserDirectoryClient;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
class ClinicServiceApplicationTests {

    @MockitoBean
    private UserDirectoryClient userDirectoryClient;

    @Test
    void contextLoads() {
    }
}
