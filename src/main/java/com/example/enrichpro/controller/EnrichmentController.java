package com.example.enrichpro.controller;

import com.example.enrichpro.dto.EnrichmentRequest;
import com.example.enrichpro.queue.QueueService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/enrich")
@RequiredArgsConstructor
@Slf4j
public class EnrichmentController {

    /*
        RabbitMQ Queue Publisher Service
     */
    private final QueueService queueService;

    /**
     * Queue LinkedIn profile enrichment request
     *
     * Example:
     * /enrich?linkedin=https://linkedin.com/in/test-user
     */
    @GetMapping
    public ResponseEntity<String> enrich(
            @RequestParam String linkedin
    ) {

        log.info(
                "Received enrichment request for LinkedIn URL: {}",
                linkedin
        );

        /*
            Build enrichment request DTO
         */
        EnrichmentRequest request =
                EnrichmentRequest.builder()

                        .requestId(
                                UUID.randomUUID()
                        )

                        .linkedinUrl(
                                linkedin
                        )

                        /*
                            Temporary mock values
                            Replace later with actual Lusha response
                         */
                        .fullName(
                                "Pending Enrichment"
                        )

                        .company(
                                "Pending"
                        )

                        .email(
                                "Pending"
                        )

                        .phone(
                                "Pending"
                        )

                        .status(
                                "QUEUED"
                        )

                        .build();

        log.debug(
                "Publishing enrichment request with ID: {}",
                request.getRequestId()
        );

        /*
            Publish request to RabbitMQ
         */
        queueService.publish(request);

        log.info(
                "Enrichment request queued successfully. Request ID: {}",
                request.getRequestId()
        );

        return ResponseEntity.ok(
                "Queued Successfully"
        );
    }
}