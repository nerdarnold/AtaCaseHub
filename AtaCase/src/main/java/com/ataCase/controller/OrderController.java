package com.ataCase.controller;

import com.ataCase.model.dto.request.OrderCreateRequest;
import com.ataCase.model.dto.response.OrderResponse;
import com.ataCase.model.entity.Asset;
import com.ataCase.service.AssetService;
import com.ataCase.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final AssetService assetService;

    @PostMapping
    public OrderResponse createOrder(@Valid @RequestBody OrderCreateRequest request, Authentication auth) {
        String customerId = auth.getName();
        if (!isAdmin(auth) && !customerId.equals(request.getCustomerId())) {
            throw new RuntimeException("Customers can only create orders for themselves");
        }
        assertCustomerScope(auth, request.getCustomerId());
        return orderService.createOrder(request);
    }

    @GetMapping
    public List<OrderResponse> listOrders(
            @RequestParam String customerId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            Authentication auth) {
        if (!isAdmin(auth) && !auth.getName().equals(customerId)) {
            throw new RuntimeException("Customers can only view their own orders");
        }
        return orderService.listOrders(customerId, start, end);
    }

    @DeleteMapping("/{orderId}")
    public void cancelOrder(@PathVariable String orderId, Authentication auth) {
        OrderResponse order = orderService.getOrder(orderId);
        if (!isAdmin(auth) && !auth.getName().equals(order.getCustomerId())) {
            throw new RuntimeException("Customers can only cancel their own orders");
        }
        assertCustomerScope(auth, order.getCustomerId());
        orderService.cancelOrder(orderId);
    }

    @GetMapping("/assets")
    public List<Asset> listAssets(@RequestParam String customerId, Authentication auth) {
        if (!isAdmin(auth) && !auth.getName().equals(customerId)) {
            throw new RuntimeException("Customers can only view their own assets");
        }
        return assetService.listAssets(customerId);
    }

    private boolean isAdmin(Authentication auth) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }

    private void assertCustomerScope(Authentication auth, String customerId) {
        if (isAdmin(auth)) return;
        if (!auth.getName().equals(customerId)) {
            throw new AccessDeniedException("Bu müşteri için yetkin yok");
        }
    }
}