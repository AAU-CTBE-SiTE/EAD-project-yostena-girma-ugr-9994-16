package com.mindcare.appointment.config;

import com.mindcare.appointment.client.ClinicServiceProperties;
import com.mindcare.appointment.client.UserServiceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
@EnableConfigurationProperties({
        UserServiceProperties.class,
        ClinicServiceProperties.class,
        AppointmentProperties.class,
        PaymentProperties.class
})
public class RestClientConfig {

    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient userServiceRestClient(RestClient.Builder loadBalancedRestClientBuilder, UserServiceProperties properties) {
        return timedClient(loadBalancedRestClientBuilder.clone(), properties.getConnectTimeoutMs(), properties.getReadTimeoutMs());
    }

    @Bean
    public RestClient clinicServiceRestClient(RestClient.Builder loadBalancedRestClientBuilder, ClinicServiceProperties properties) {
        return timedClient(loadBalancedRestClientBuilder.clone(), properties.getConnectTimeoutMs(), properties.getReadTimeoutMs());
    }

    private RestClient timedClient(RestClient.Builder builder, int connectTimeoutMs, int readTimeoutMs) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(connectTimeoutMs))
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));
        return builder.requestFactory(requestFactory).build();
    }
}
