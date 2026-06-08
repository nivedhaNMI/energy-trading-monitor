package com.energytrading.kafka.producer;

import com.energytrading.kafka.PriceTickEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes energy price tick events to the Kafka topic.
 *
 * In production this would receive data from a real market data vendor
 * (e.g. Bloomberg, Refinitiv) or an exchange's proprietary API.
 * Here it is called by the PriceSimulator to generate synthetic data.
 *
 * Uses async send with explicit success/failure callbacks so we never
 * block the calling thread — critical for low-latency pipelines.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PriceTickProducer {

    private final KafkaTemplate<String, PriceTickEvent> kafkaTemplate;

    @Value("${app.kafka.topics.price-ticks}")
    private String topic;

    /**
     * Publishes a price tick event keyed by instrument so that all ticks
     * for the same instrument land on the same partition — preserving
     * ordering per instrument.
     */
    public void publish(PriceTickEvent event) {
        CompletableFuture<SendResult<String, PriceTickEvent>> future =
                kafkaTemplate.send(topic, event.instrument(), event);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish price tick for instrument={} price={}",
                        event.instrument(), event.priceEurMwh(), ex);
            } else {
                log.debug("Published price tick: instrument={} price={} partition={} offset={}",
                        event.instrument(),
                        event.priceEurMwh(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}
