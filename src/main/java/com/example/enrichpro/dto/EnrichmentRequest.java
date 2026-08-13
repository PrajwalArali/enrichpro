package com.example.enrichpro.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EnrichmentRequest {

    /*
        Unique identifier for tracking the enrichment request
     */
    private UUID requestId;

    /*
        LinkedIn profile URL to enrich
     */
    private String linkedinUrl;

    /*
        Full name of the lead/person
     */
    private String fullName;

    /*
        Company name
     */
    private String company;

    /*
        Professional email
     */
    private String email;

    /*
        Contact phone number
     */
    private String phone;

    /*
        Enrichment status
        Example:
        SUCCESS
        FAILED
        PARTIAL
     */
    private String status;
}