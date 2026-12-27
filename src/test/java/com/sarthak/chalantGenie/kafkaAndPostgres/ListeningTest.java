package com.sarthak.chalantGenie.kafkaAndPostgres;


import com.sarthak.chalantGenie.inventory.InventoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.awaitility.*;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

@SpringBootTest(properties = {"scheduling.enabled=false","spring.kafka.listener.auto-startup=true"})
@Import(TestcontainersConfig.class)
public class ListeningTest {
    @Autowired
    KafkaTemplate<String, String> kafkaTemplate;
    @Autowired @MockitoSpyBean
    InventoryService inventoryService;
    public void test() {

    }
}
