package com.sarthak.chalantGenie.kafkaAndPostgres;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(
        properties =
                {"scheduling.enabled = false",
                        "spring.kafka.listener.auto-startup=false"
                })
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
public class DuplicateTest {
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    MockMvc mockMvc;
    @Test
    public void duplicateTest() throws Exception {
        String body = "{\"orderId\":\"o1\",\"products\":[{\"productId\":\"p1\",\"qty\":10},{\"productId\":\"p2\",\"qty\":10}]}";
        mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isAccepted());

        mockMvc.perform(post("/orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isAccepted());

        int a = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM orders where order_id = ?", Integer.class, "o1");
        int b = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM order_items where order_id = ?", Integer.class, "o1");
        int c = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM outbox_order where order_id = ?", Integer.class, "o1");
        assertEquals(1,a);
        assertEquals(2, b);
        assertEquals(1, c);
    }
}
