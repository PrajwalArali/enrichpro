package com.example.enrichpro.controller;

import com.example.enrichpro.service.GoogleSheetsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test-sheet")
@RequiredArgsConstructor
@Slf4j
public class GoogleSheetsController {

    private final GoogleSheetsService googleSheetsService;

    @GetMapping
    public ResponseEntity<String> testGoogleSheet() {
        try {
            log.info("Received request to test Google Sheet integration");
            googleSheetsService.appendTestRow();
            log.info("Test row appended successfully via REST endpoint");
            return ResponseEntity.ok("Google Sheet Updated Successfully");
        } catch (Exception e) {
            log.error("Error testing Google Sheet integration", e);
            return ResponseEntity.status(500).body("Failed to update Google Sheet: " + e.getMessage());
        }
    }
}
