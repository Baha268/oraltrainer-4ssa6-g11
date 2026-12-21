package com.oraltrainer.simulationservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ pour simulation-service (exchange oral.events + queue feedback.generated + DLQ).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_ORAL_EVENTS = "oral.events";
    public static final String QUEUE_SIMULATION_FEEDBACK = "simulation.feedback.queue";
    public static final String DLQ_SIMULATION_FEEDBACK = "simulation.feedback.queue.dlq";

    @Bean
    public TopicExchange oralEventsExchange() {
        return new TopicExchange(EXCHANGE_ORAL_EVENTS, true, false);
    }

    @Bean
    public Queue simulationFeedbackDlq() {
        return QueueBuilder.durable(DLQ_SIMULATION_FEEDBACK).build();
    }

    @Bean
    public Queue simulationFeedbackQueue() {
        return QueueBuilder.durable(QUEUE_SIMULATION_FEEDBACK)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", DLQ_SIMULATION_FEEDBACK)
                .build();
    }

    @Bean
    public Binding bindingFeedbackGenerated(Queue simulationFeedbackQueue, TopicExchange oralEventsExchange) {
        return BindingBuilder.bind(simulationFeedbackQueue).to(oralEventsExchange).with("feedback.generated");
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
