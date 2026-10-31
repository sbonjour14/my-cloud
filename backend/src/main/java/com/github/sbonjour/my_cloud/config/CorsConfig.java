package com.github.sbonjour.my_cloud.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * CORS configuration of the application.
 * Allows the front-end applications (production site and local development
 * server)
 * to call the API from the browser, including requests carrying cookies.
 */
@Configuration
public class CorsConfig {

    /**
     * Defines the CORS rules applied to every endpoint ({@code /**}).
     * Allowed origins are the production site and the local development server.
     * Allowed methods are GET, POST, PUT, PATCH, DELETE and OPTIONS, and all
     * headers
     * are allowed. Credentials (cookies) are allowed, which is required for the
     * authentication cookie to be sent.
     *
     * @return the source of CORS configuration used by Spring Security
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("https://cloud.sbonjour.com", "http://localhost:5173"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}