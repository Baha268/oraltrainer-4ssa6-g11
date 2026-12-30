package com.oraltrainer.recordingservice.producer;

import com.oraltrainer.recordingservice.config.RabbitMQConfig;
import com.oraltrainer.recordingservice.dto.OralEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Publie sur l'exchange oral.events une fois la transaction validée : le consommateur
 * retrouve toujours la donnée en base, et rien n'est annoncé si l'opération est annulée.
 */
@Component
public class OralEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OralEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;

    public OralEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    public void publish(OralEvent event) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(event);
                }
            });
        } else {
            send(event);
        }
    }

    private void send(OralEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_ORAL_EVENTS, event.getEventType(), event);
            log.info("[RabbitMQ PRODUCER] recording-service ---> {} (eventId={}, payload={})",
                    event.getEventType(), event.getEventId(), event.getPayload());
        } catch (AmqpException ex) {
            log.error("[RabbitMQ PRODUCER] {} non publié, broker injoignable (eventId={})", event.getEventType(), event.getEventId(), ex);
        }
    }
}
