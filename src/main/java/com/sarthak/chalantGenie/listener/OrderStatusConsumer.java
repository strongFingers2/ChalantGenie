package com.sarthak.chalantGenie.listener;

import com.sarthak.chalantGenie.order.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
public class OrderStatusConsumer {
    private static final Logger logger = LoggerFactory.getLogger(OrderStatusConsumer.class);
    private final JsonMapper jsonMapper;
    private final OrderService orderService;
    public OrderStatusConsumer(JsonMapper jsonMapper, OrderService orderService) {
        this.jsonMapper = jsonMapper;
        this.orderService = orderService;
    }
    public record ItemEvent (String eventType, String orderId, String productId) {};
    @KafkaListener(topics = {"item_reserved", "item_not_reserved"}, groupId = "order")
    void listen(String payload, Acknowledgment ack) {
        ItemEvent itemEvent;
        try {
            itemEvent = jsonMapper.readValue(payload, ItemEvent.class);
        }
        catch (Exception e) {
            logger.error("Could not parse payload, discarding : {}", payload, e);
            ack.acknowledge();
            return;
        }
        String eventType = itemEvent.eventType();
        String orderId = itemEvent.orderId();
        String productId = itemEvent.productId();
        orderService.make_changes(orderId, productId, eventType);
        ack.acknowledge();
    }
}
