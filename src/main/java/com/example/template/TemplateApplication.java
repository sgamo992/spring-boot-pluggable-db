package com.example.template;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the application and root of component scanning.
 */
@SpringBootApplication
public class TemplateApplication {

    /**
     * Starts the Spring context.
     *
     * @param args command line arguments, passed to Spring Boot as configuration properties
     */
    public static void main(String[] args) {
        SpringApplication.run(TemplateApplication.class, args);
    }
}
