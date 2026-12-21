package com.oraltrainer.progressservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ pour progress-service (exchange oral.events + bindings feedback/simulation + DLQ).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_ORAL_EVENTS = "oral.events";
    public static final String QUEUE_PROGRESS_EVENTS = "progress.events.queue";
    public static final String DLQ_PROGRESS_EVENTS = "progress.events.queue.dlq";

    @Bean
    public TopicExchange oralEventsExchange() {
        return new TopicExchange(EXCHANGE_ORAL_EVENTS, true, false);
    }

    @Bean
    public Queue progressEventsDlq() {
        return QueueBuilder.durable(DLQ_PROGRESS_EVENTS).build();
    }

    @Bean
    public Queue progressEventsQueue() {
        return QueueBuilder.durable(QUEUE_PROGRESS_EVENTS)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", DLQ_PROGRESS_EVENTS)
                .build();
    }

    @Bean
    public Binding bindingFeedbackGenerated(Queue progressEventsQueue, TopicExchange oralEventsExchange) {
        return BindingBuilder.bind(progressEventsQueue).to(oralEventsExchange).with("feedback.generated");
    }

    @Bean
    public Binding bindingFeedbackValidated(Queue progressEventsQueue, TopicExchange oralEventsExchange) {
        return BindingBuilder.bind(progressEventsQueue).to(oralEventsExchange).with("feedback.validated");
    }

    @Bean
    public Binding bindingSimulationCompleted(Queue progressEventsQueue, TopicExchange oralEventsExchange) {
        return BindingBuilder.bind(progressEventsQueue).to(oralEventsExchange).with("simulation.completed");
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
