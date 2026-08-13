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
public class RetryJob {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Original LinkedIn URL
    private String linkedinUrl;

    // Related enrichment log
    private Long enrichmentLogId;

    // Current retry count
    private Integer retryCount;

    // Maximum retries allowed
    private Integer maxRetries;

    // Why retry happened
    private String errorMessage;

    // Retry status
    @Enumerated(EnumType.STRING)
    private RetryStatus status;

    // Next retry execution time
    private LocalDateTime nextRetryAt;

    // Last retry timestamp
    private LocalDateTime lastRetryAt;

    // Created timestamp
    private LocalDateTime createdAt;
}