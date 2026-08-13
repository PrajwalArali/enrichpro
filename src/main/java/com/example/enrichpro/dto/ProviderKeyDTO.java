package com.example.enrichpro.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProviderKeyDTO {

    private String providerName;

    private String apiKey;

    private Long creditsRemaining;

    private Integer priority;
}
