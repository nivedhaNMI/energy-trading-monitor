package com.energytrading.kafka.consumer;

import com.energytrading.kafka.PriceTickEvent;
import com.energytrading.service.PriceIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Kafka consumer for energy price tick events.
 *
 * Consumer group: energy-monitor-group
 * — All instances in this group share partition consumption,
 *   giving horizontal scalability: add more app instances and
 *   Kafka automatically rebalances partitions across them.
 *
 * Error handling: Spring Kafka's default retry with backoff.
 * Dead-letter topic configured in KafkaConfig for poison pills.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PriceTickConsumer {

    private final PriceIngestionService priceIngestionService;

    @KafkaListener(
            topics    = "${app.kafka.topics.price-ticks}",
            groupId   = "${spring.kafka.consumer.group-id}",
            containerFactory = "priceTickListenerContainerFactory"
    )
    public void onPriceTick(
            @Payload PriceTickEvent event,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset
    ) {
        log.debug("Received price tick: instrument={} price={} partition={} offset={}",
                event.instrument(), event.priceEurMwh(), partition, offset);

        priceIngestionService.ingest(event);
    }
}
