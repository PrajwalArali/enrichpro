package com.example.enrichpro.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SuppressWarnings("deprecation")
public class RabbitMQConfig {

    // Queue names
    public static final String ENRICHMENT_REQUEST_QUEUE =
            "enrichment.request.queue";

    public static final String ENRICHMENT_RESPONSE_QUEUE =
            "enrichment.response.queue";

    public static final String ENRICHMENT_DLQ =
            "enrichment.dlq";

    // Exchange names
    public static final String ENRICHMENT_EXCHANGE =
            "enrichment.exchange";

    public static final String DLX_EXCHANGE =
            "enrichment.dlx";

    // Routing keys
    public static final String ENRICHMENT_ROUTING_KEY =
            "enrichment.request";

    public static final String ENRICHMENT_RESPONSE_ROUTING_KEY =
            "enrichment.response";

    public static final String DLQ_ROUTING_KEY =
            "enrichment.dlq";

    // Queues

    @Bean
    public Queue enrichmentRequestQueue() {

        return QueueBuilder
                .durable(ENRICHMENT_REQUEST_QUEUE)
                .withArgument(
                        "x-dead-letter-exchange",
                        DLX_EXCHANGE
                )
                .withArgument(
                        "x-dead-letter-routing-key",
                        DLQ_ROUTING_KEY
                )
                .build();
    }

    @Bean
    public Queue enrichmentResponseQueue() {

        return QueueBuilder
                .durable(ENRICHMENT_RESPONSE_QUEUE)
                .build();
    }

    @Bean
    public Queue enrichmentDLQ() {

        return QueueBuilder
                .durable(ENRICHMENT_DLQ)
                .build();
    }

    // Exchanges

    @Bean
    public TopicExchange enrichmentExchange() {

        return new TopicExchange(
                ENRICHMENT_EXCHANGE,
                true,
                false
        );
    }

    @Bean
    public TopicExchange dlxExchange() {

        return new TopicExchange(
                DLX_EXCHANGE,
                true,
                false
        );
    }

    // Bindings

    @Bean
    public Binding enrichmentRequestBinding(
            Queue enrichmentRequestQueue,
            TopicExchange enrichmentExchange
    ) {

        return BindingBuilder
                .bind(enrichmentRequestQueue)
                .to(enrichmentExchange)
                .with(ENRICHMENT_ROUTING_KEY);
    }

    @Bean
    public Binding enrichmentResponseBinding(
            Queue enrichmentResponseQueue,
            TopicExchange enrichmentExchange
    ) {

        return BindingBuilder
                .bind(enrichmentResponseQueue)
                .to(enrichmentExchange)
                .with(ENRICHMENT_RESPONSE_ROUTING_KEY);
    }

    @Bean
    public Binding dlqBinding(
            Queue enrichmentDLQ,
            TopicExchange dlxExchange
    ) {

        return BindingBuilder
                .bind(enrichmentDLQ)
                .to(dlxExchange)
                .with(DLQ_ROUTING_KEY);
    }

    // JSON Message Converter

    @Bean
    public Jackson2JsonMessageConverter
    jackson2JsonMessageConverter() {

        return new Jackson2JsonMessageConverter();
    }

    // RabbitTemplate

    @Bean
    public RabbitTemplate rabbitTemplate(
            ConnectionFactory connectionFactory
    ) {

        RabbitTemplate rabbitTemplate =
                new RabbitTemplate(connectionFactory);

        rabbitTemplate.setMessageConverter(
                jackson2JsonMessageConverter()
        );

        return rabbitTemplate;
    }
}