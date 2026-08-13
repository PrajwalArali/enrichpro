package com.example.enrichpro.queue;
import com.example.enrichpro.config.RabbitMQConfig;
import com.example.enrichpro.dto.EnrichmentRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class QueueService {

    @Qualifier("rabbitTemplate")
    private final RabbitTemplate rabbitTemplate;

    public void publish(
            EnrichmentRequest request
    ) {

        log.info(
                "Publishing enrichment request with ID: {}",
                request.getRequestId()
        );

        rabbitTemplate.convertAndSend(
                RabbitMQConfig.ENRICHMENT_EXCHANGE,
                RabbitMQConfig.ENRICHMENT_ROUTING_KEY,
                request
        );
    }
}