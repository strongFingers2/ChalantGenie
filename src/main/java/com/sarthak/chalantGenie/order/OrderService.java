package com.sarthak.chalantGenie.order;

import com.sarthak.chalantGenie.listener.OrderPlacedListener;
import org.springframework.jdbc.core.JdbcTemplate;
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
    public OrderService(JdbcTemplate jdbcTemplate, JsonMapper jsonMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.jsonMapper = jsonMapper;
    }
    public record Item(String product_id, int qty) {}
    public record OrderPlaced(String order_id, List<Item> products) {}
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
}
