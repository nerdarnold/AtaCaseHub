package com.ataCase.controller;

import com.ataCase.model.dto.response.OrderResponse;
import com.ataCase.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminController {

    private final OrderService orderService;

    @PutMapping("/orders/{orderId}/match")
    public OrderResponse matchOrder(@PathVariable String orderId) {
        return orderService.matchOrder(orderId);
    }
}

