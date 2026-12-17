package com.sarthak.chalantGenie.order;

import com.sarthak.chalantGenie.listener.OrderPlacedListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class OrderService {
    private final JdbcTemplate jdbcTemplate;
    private final JsonMapper jsonMapper;
    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);
    public OrderService(JdbcTemplate jdbcTemplate, JsonMapper jsonMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.jsonMapper = jsonMapper;
    }
    public record Item(String product_id, int qty) {}
    public record OrderPlaced(String order_id, List<Item> products) {}
    public record ItemEvent(String evenType, String orderId, String productId) {}
    private String validate(OrderPlaced order) {
        if (order == null) {
            return "payload was JSON null";
        }
        if (order.order_id() == null || order.order_id().isBlank()) {
            return "missing or blank order_id";
        }
        if (order.products() == null || order.products().isEmpty()) {
            return "order " + order.order_id() + " has no products";
        }
        Set<String> seen = new HashSet<>();
        for (Item item : order.products()) {
            if (item == null || item.product_id() == null || item.product_id().isBlank()) {
                return "order " + order.order_id() + " has an item with a missing product_id";
            }
            if (item.qty() <= 0) {
                return "order " + order.order_id() + ", product " + item.product_id()
                        + " has non-positive qty " + item.qty();
            }
            if (!seen.add(item.product_id())) {
                return "order " + order.order_id() + " lists product " + item.product_id() + " twice";
            }
        }
        return null;
    }
    @Transactional
    public void createOrder(OrderPlaced orderPlaced, int qty, String status) {
        if (validate(orderPlaced) == null) {
            String command1 = "INSERT INTO orders (order_id) VALUES (?) ON CONFLICT (order_id) DO NOTHING";
            int d1 = jdbcTemplate.update(command1, orderPlaced.order_id());
            if (d1 == 0) {
                System.out.println("It already exists.");
                return;
            }
            for (Item item : orderPlaced.products()) {
                String command2 = "INSERT INTO order_items (order_id, product_id, qty) VALUES (?, ?, ?) ON CONFLICT (order_id, product_id) DO NOTHING";
                int d2 = jdbcTemplate.update(command2, orderPlaced.order_id(), item.product_id(), item.qty());
                if (d2 == 0) {
                    System.out.println("It already exists");
                }
            }
                String payload = jsonMapper.writeValueAsString(orderPlaced);
                String command3 = "INSERT INTO outbox_order (order_id, payload) VALUES (?, CAST(? AS JSONB)) ON CONFLICT (order_id) DO nothing";
                int d3 = jdbcTemplate.update(command3, orderPlaced.order_id(), payload);
                if (d3 == 0) {
                    System.out.println("It already exists");
                }
            }
        else {
            System.out.println(validate(orderPlaced));
            throw new IllegalStateException();
        }
    }

    @Transactional
    public void make_changes(String orderId, String productId, String eventType) {
        String codedEvent = (("ItemReserved").equals(eventType) ? "RESERVED" : "OUT_OF_STOCK");

        int change = jdbcTemplate.update("UPDATE order_items set status = ? WHERE order_id = ?" +
                " AND product_id = ? AND status = 'PENDING'", codedEvent, orderId, productId);
        Integer count = jdbcTemplate.queryForObject("SELECT count(*) FROM order_items WHERE " +
                "status = 'PENDING' AND order_id = ?", Integer.class, orderId);
        if (change == 0) {
            return ;
        }
        if (count > 0) {
            return;
        }
        count = jdbcTemplate.queryForObject("SELECT count(*) FROM order_items WHERE " +
                "status = 'OUT_OF_STOCK' AND order_id = ?", Integer.class, orderId);
        if (count > 0) {
            logger.info("Not able to reserve to all items due to shortage of stock.");
            int cc = jdbcTemplate.update("UPDATE orders SET status = 'OUT_OF_STOCK' WHERE order_id = ? AND status = 'PLACED'", orderId);
            return;
        }
        if (count == 0) {
            logger.info("Reserved all items in the list.");
            int cc = jdbcTemplate.update("UPDATE orders SET status = 'RESERVED' WHERE order_id = ? AND status = 'PLACED'", orderId);
            return;
        }
    }
}
