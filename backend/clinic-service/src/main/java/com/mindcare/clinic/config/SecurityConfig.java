package com.mindcare.clinic.config;

import com.mindcare.clinic.security.JwtAuthenticationFilter;
import com.mindcare.clinic.security.JwtProperties;
import com.mindcare.clinic.security.SecurityProblemHandlers;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            SecurityProblemHandlers securityProblemHandlers
    ) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(securityProblemHandlers)
                        .accessDeniedHandler(securityProblemHandlers)
                )
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/actuator/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/clinic/**", "/api/psychiatrists/**", "/api/availability/**").permitAll()
                        .requestMatchers("/api/clinic/**").hasRole("ADMINISTRATOR")
                        .requestMatchers(HttpMethod.POST, "/api/psychiatrists").hasRole("ADMINISTRATOR")
                        .requestMatchers(HttpMethod.PUT, "/api/psychiatrists/**").hasRole("ADMINISTRATOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/psychiatrists/**").hasRole("ADMINISTRATOR")
                        .requestMatchers("/api/availability/**").hasAnyRole("PSYCHIATRIST", "ADMINISTRATOR")
                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
