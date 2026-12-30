package com.oraltrainer.feedbackservice.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ pour feedback-service (exchange oral.events + queue recording.analysed + DLQ).
 */
@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE_ORAL_EVENTS = "oral.events";
    public static final String QUEUE_FEEDBACK_RECORDING = "feedback.recording.queue";
    public static final String DLQ_FEEDBACK_RECORDING = "feedback.recording.queue.dlq";

    @Bean
    public TopicExchange oralEventsExchange() {
        return new TopicExchange(EXCHANGE_ORAL_EVENTS, true, false);
    }

    @Bean
    public Queue feedbackRecordingDlq() {
        return QueueBuilder.durable(DLQ_FEEDBACK_RECORDING).build();
    }

    @Bean
    public Queue feedbackRecordingQueue() {
        return QueueBuilder.durable(QUEUE_FEEDBACK_RECORDING)
                .withArgument("x-dead-letter-exchange", "")
                .withArgument("x-dead-letter-routing-key", DLQ_FEEDBACK_RECORDING)
                .build();
    }

    @Bean
    public Binding bindingRecordingAnalysed(Queue feedbackRecordingQueue, TopicExchange oralEventsExchange) {
        return BindingBuilder.bind(feedbackRecordingQueue).to(oralEventsExchange).with("recording.analysed");
    }

    @Bean
    public MessageConverter jackson2JsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}
