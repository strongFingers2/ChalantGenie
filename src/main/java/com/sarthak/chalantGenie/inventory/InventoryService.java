package com.sarthak.chalantGenie.inventory;

import com.sarthak.chalantGenie.order.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.sarthak.chalantGenie.order.OrderService.OrderPlaced;
import com.sarthak.chalantGenie.order.OrderService.Item;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class InventoryService {
    private final JdbcTemplate jdbcTemplate;
    private static final Logger logger = LoggerFactory.getLogger(InventoryService.class);
    public InventoryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }
    @Transactional
    public void reserveOrder(OrderService.OrderPlaced orderPlaced) {
        String orderId = orderPlaced.order_id();
        String command = "INSERT INTO processed_orders (order_id) VALUES (?) ON CONFLICT DO NOTHING";
        int f = jdbcTemplate.update(command, orderId);
        if (f == 0) {
            return;
        }
        List<Item> productsDummy = orderPlaced.products();
        List<Item> products = new ArrayList<>(productsDummy);
        products.sort(Comparator.comparing(Item::product_id));
        boolean flag = false;
        int index = 0;
        for (Item item : products) {
            String productId = item.product_id();
            List<Integer> availableList = jdbcTemplate.queryForList("SELECT stock FROM inventory WHERE product_id = ? FOR UPDATE", Integer.class, productId);
            int required = item.qty();
            if (availableList.isEmpty()) {
                logger.info("I dont have the given the product.");
                return;
            }
            int available = availableList.get(0);
            if (required > available) {
                flag = true;
                logger.error("Insufficient product {}, required: {}, available: {}", productId, required, available);
            }
            index += 1;
        }
        index = 0;
        for (Item item : products) {
            boolean status = !flag;
            String cc = "INSERT INTO outbox (order_id, product_id, reserved) " +
                    "VALUES (?,?,?)";
            int dummy = jdbcTemplate.update(cc, orderId, item.product_id(), status);
        }
        if (!flag) {
            for (Item item : products) {
                String cc = "UPDATE inventory SET stock = stock - ?  " +
                        "WHERE product_id = ?";
                int dummy = jdbcTemplate.update(cc, item.qty(), item.product_id());
            }
        }
        return ;
    }
}
