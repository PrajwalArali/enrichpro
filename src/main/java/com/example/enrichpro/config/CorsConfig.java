package com.example.enrichpro.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * CORS Configuration - Allows all origins, methods, and headers
 * Enables cross-origin requests from any source
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {
//
    /**
     * Configure CORS mappings for all endpoints
     * Allows requests from any origin (*) with any HTTP method and headers
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")
                // Allow requests from any origin
                .allowedOrigins("*")
                // Allow all HTTP methods (GET, POST, PUT, DELETE, OPTIONS, etc.)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH")
                // Allow all headers in requests
                .allowedHeaders("*")
                // Allow credentials to be included in requests
                .allowCredentials(false)
                // Cache preflight response for 1 hour (3600 seconds)
                .maxAge(3600);
    }
}
