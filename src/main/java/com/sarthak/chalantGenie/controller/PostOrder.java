package com.sarthak.chalantGenie.controller;

import com.sarthak.chalantGenie.order.OrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import com.sarthak.chalantGenie.order.OrderService.Item;

import java.util.ArrayList;
import java.util.List;

@RestController
public class PostOrder {
    private final OrderService orderService;
    public PostOrder(OrderService orderService) {
        this.orderService = orderService;
    }
    public record RequestItem(
            @NotBlank String productId,
            @Min(1) int qty
    ){};
    public record RequestOrderPlaced(
            @NotBlank String orderId,
            @NotEmpty @Valid List<RequestItem> products
    ){};
    @PostMapping("/orders")
    public ResponseEntity<Void> placeOrder(@Valid @RequestBody RequestOrderPlaced requestOrderPlaced) {
        String orderId = requestOrderPlaced.orderId();
        List<Item> products = new ArrayList<>();
        for (RequestItem requestItem : requestOrderPlaced.products()) {
            String productId = requestItem.productId();
            int qty = requestItem.qty();
            Item item = new Item(productId, qty);
            products.add(item);
        }
        OrderService.OrderPlaced orderPlaced = new OrderService.OrderPlaced(orderId, products);
        orderService.createOrder(orderPlaced);
        return ResponseEntity.accepted().build();
    }
}
