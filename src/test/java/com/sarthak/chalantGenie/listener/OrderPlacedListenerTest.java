package com.sarthak.chalantGenie.listener;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;


import tools.jackson.databind.json.JsonMapper;
import com.sarthak.chalantGenie.inventory.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.support.Acknowledgment;

@ExtendWith(MockitoExtension.class)   // turns on @Mock
class OrderPlacedListenerTest {

    @Mock InventoryService inventoryService;   // fake #1
    @Mock Acknowledgment ack;                  // fake #2

    OrderPlacedListener listener;              // the real class under test

    @BeforeEach                                // runs before every @Test
    void setUp() {
        JsonMapper mapper = new JsonMapper();
        listener = new OrderPlacedListener(mapper, inventoryService);
    }

    @Test
    void validOrder_reservesEachItem_thenAcksOnce() {
        String payload = """
        {"order_id":"o1",
         "products":[{"product_id":"p1","qty":1},
                  {"product_id":"p2","qty":2}]}
        """;
        listener.listen(payload, ack);
        InOrder order = inOrder(inventoryService, ack);
        order.verify(inventoryService).reserve("o1", "p1", 1);
        order.verify(inventoryService).reserve("o1", "p2", 2);
        order.verify(ack).acknowledge();
    }
    @Test
    void reserveFails_OnSecondItem_thenDoesNotAck() {
        String payload = """
        {"order_id":"o1",
         "products":[{"product_id":"p1","qty":1},
                  {"product_id":"p2","qty":2}]}
        """;
        doReturn(true).when(inventoryService).reserve("o1", "p1", 1);
        doThrow(new RuntimeException("DB Down")).when(inventoryService).reserve("o1", "p2", 2);

        RuntimeException ex = assertThrows(RuntimeException.class, () -> listener.listen(payload, ack));
        System.out.println(ex);
        verify(inventoryService).reserve("o1", "p1", 1);
        verify(inventoryService).reserve("o1", "p2", 2);   // attempted, and it threw
        verify(ack, never()).acknowledge();
    }
}