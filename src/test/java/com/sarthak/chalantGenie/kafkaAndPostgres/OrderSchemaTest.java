package com.sarthak.chalantGenie.kafkaAndPostgres;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@Import(TestcontainersConfig.class)

@SpringBootTest
public class OrderSchemaTest {
    @Autowired JdbcTemplate jdbcTemplate;
    @Test
    public void testSchema() {
        int a = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM ORDERS", Integer.class);
        assert (a == 0) ;
    }
}
