package com.sarthak.chalantGenie.kafkaAndPostgres;

import com.sarthak.chalantGenie.inventory.InventoryService;
import com.sarthak.chalantGenie.order.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;


@Import(TestcontainersConfig.class)
@SpringBootTest
public class mixOrderTest {
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired InventoryService inventoryService;
    @Test
    public void OrderTest() {
        jdbcTemplate.update("INSERT INTO inventory (product_id, stock) VALUES (?, ?)","p1", 5);
        jdbcTemplate.update("INSERT INTO inventory (product_id, stock) VALUES (?, ?)", "p2", 2);
        OrderService.OrderPlaced orderPlaced ;
        List<OrderService.Item> products = List.of(new OrderService.Item("p1", 2), new OrderService.Item("p2", 3));
        orderPlaced = new OrderService.OrderPlaced("o1", products);
        inventoryService.reserveOrder(orderPlaced);
        int s1 = jdbcTemplate.queryForObject("SELECT stock FROM inventory WHERE product_id = ?", Integer.class, "p1");
        assertEquals(5, s1);
        int s2 = jdbcTemplate.queryForObject("SELECT stock FROM inventory WHERE product_id = ?", Integer.class, "p2");
        assertEquals(2, s2);List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT product_id, reserved FROM outbox WHERE order_id = ? ORDER BY product_id", "o1");

        assertEquals(2, rows.size());
        assertEquals("p1", rows.get(0).get("product_id"));
        assertFalse((Boolean) rows.get(0).get("reserved"));
        assertEquals("p2", rows.get(1).get("product_id"));
        assertFalse((Boolean) rows.get(1).get("reserved"));
    }
}
