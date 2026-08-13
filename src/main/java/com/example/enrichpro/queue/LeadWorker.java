package com.example.enrichpro.queue;

import com.example.enrichpro.config.RabbitMQConfig;
import com.example.enrichpro.dto.EnrichmentRequest;
import com.example.enrichpro.service.GoogleSheetsService;
import com.example.enrichpro.service.LushaService;
import com.example.enrichpro.Repo.EnrichmentLogRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LeadWorker {

    private final GoogleSheetsService googleSheetsService;

    private final LushaService lushaService;

    private final EnrichmentLogRepo enrichmentLogRepo;

    @RabbitListener(
            queues = RabbitMQConfig.ENRICHMENT_REQUEST_QUEUE
    )
    public void process(
            EnrichmentRequest request
    ) {

        try {

            log.info(
                    "Processing enrichment request with ID: {}",
                    request.getRequestId()
            );

            log.info(
                    "LinkedIn URL: {}",
                    request.getLinkedinUrl()
            );

            /*
             * Start enrichment
             */
            log.info(
                    "Starting Lusha enrichment"
            );

            EnrichmentRequest enrichedRequest =
                    lushaService.enrichLinkedin(
                            request
                    );

            log.info(
                    "Lusha enrichment completed. Status: {}",
                    enrichedRequest.getStatus()
            );

            /*
             * Append to Google Sheets
             */
            log.info(
                    "Starting Google Sheets append"
            );

            googleSheetsService.appendEnrichmentRow(
                    enrichedRequest
            );

            log.info(
                    "Google Sheets append completed successfully for request ID: {}",
                    request.getRequestId()
            );

            /*
             * Save to database
             */
            log.info(
                    "Starting database save for enrichment data"
            );

            googleSheetsService.saveEnrichmentToDatabase(
                    enrichedRequest,
                    enrichmentLogRepo
            );

            log.info(
                    "Database save completed successfully for request ID: {}",
                    request.getRequestId()
            );

        } catch (
                Exception e
        ) {

            /*
             * IMPORTANT:
             * Do NOT throw exception again.
             * Otherwise RabbitMQ keeps requeueing infinitely.
             */

            log.error(
                    "Error processing enrichment request with ID: {}",
                    request.getRequestId(),
                    e
            );

            log.error(
                    "Message processing failed permanently"
            );
        }
    }
}