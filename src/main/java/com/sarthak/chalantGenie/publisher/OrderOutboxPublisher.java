package com.sarthak.chalantGenie.publisher;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
public class OrderOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OrderOutboxPublisher.class);
    private final JdbcTemplate jdbc;
    private final KafkaTemplate<String, String> kafka;
    private final JsonMapper mapper;
    public OrderOutboxPublisher(JdbcTemplate jdbc, KafkaTemplate<String, String> kafka, JsonMapper mapper) {
        this.jdbc = jdbc ;
        this.kafka = kafka ;
        this.mapper = mapper ;
    }
    public record OrderOutboxRow(long sequenceId, String payload, String orderId) {};

    @Scheduled(fixedDelay = 1000)
    void publish_pending() {
        List<OrderOutboxRow> list = jdbc.query("SELECT sequence_id, order_id, payload :: text AS payload FROM outbox_order where sent_marker is NULL ORDER BY sequence_id", (rs, i)
        -> new OrderOutboxRow(rs.getLong("sequence_id"), rs.getString("payload"), rs.getString("order_id")));
        for (OrderOutboxRow row : list) {
            try {
                String topic = "order_placed";
                kafka.send(topic, row.orderId(), row.payload()).get(10, TimeUnit.SECONDS);
                jdbc.update("UPDATE order_outbox SET sent_marker = now() where sequence_id = ?", row.sequenceId());
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
            catch (Exception e) {
                log.error("Unable to publish row {}", row.sequenceId(), e);
                break;
            }
        }
    }
}
