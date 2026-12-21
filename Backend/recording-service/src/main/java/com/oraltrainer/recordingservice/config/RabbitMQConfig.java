package com.oraltrainer.recordingservice.config;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ pour recording-service (producteur sur l'exchange topic oral.events).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_ORAL_EVENTS = "oral.events";

    @Bean
    public TopicExchange oralEventsExchange() {
        return new TopicExchange(EXCHANGE_ORAL_EVENTS, true, false);
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
