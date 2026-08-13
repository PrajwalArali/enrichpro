package com.example.enrichpro.Entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrichmentLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // LinkedIn profile URL
    private String linkedinUrl;

    // Provider used (LUSHA)
    private String provider;

    // API key used
    private String apiKey;

    // Enrichment status
    @Enumerated(EnumType.STRING)
    private EnrichmentStatus status;

    // Response data
    private String fullName;

    private String company;

    private String email;

    private String phone;

    // Credits consumed
    private Integer creditsUsed;

    // Remaining credits after request
    private Integer remainingCredits;

    // HTTP response status
    private Integer responseCode;

    // Error message if failed
    private String errorMessage;

    // Processing timestamps
    private LocalDateTime requestedAt;

    private LocalDateTime completedAt;
}