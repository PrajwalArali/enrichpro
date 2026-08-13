package com.example.enrichpro.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/dummy-lusha")
@Slf4j
public class DummyLushaController {

    /**
     * Dummy API to simulate Lusha enrichment response
     *
     * Example:
     * GET /dummy-lusha/contact?linkedin=https://linkedin.com/in/john-doe
     */
    @GetMapping("/contact")
    public ResponseEntity<Map<String, Object>> getContactDetails(
            @RequestParam String linkedin
    ) {

        log.info(
                "Dummy Lusha API called for LinkedIn URL: {}",
                linkedin
        );

        Map<String, Object> response =
                new HashMap<>();

        response.put(
                "linkedinUrl",
                linkedin
        );

        response.put(
                "name",
                "John Doe"
        );

        response.put(
                "company",
                "OpenAI"
        );

        response.put(
                "designation",
                "Software Engineer"
        );

        response.put(
                "email",
                "john.doe@openai.com"
        );

        response.put(
                "phone",
                "+1-9876543210"
        );

        response.put(
                "location",
                "San Francisco, California, USA"
        );

        response.put(
                "status",
                "SUCCESS"
        );

        log.info(
                "Returning dummy enrichment response"
        );

        return ResponseEntity.ok(
                response
        );
    }
}