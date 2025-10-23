package com.ataCase.service;

import com.ataCase.model.dto.request.OrderCreateRequest;
import com.ataCase.model.dto.response.OrderResponse;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderService {
    OrderResponse createOrder(OrderCreateRequest request);
    List<OrderResponse> listOrders(String customerId, LocalDateTime start, LocalDateTime end);
    void cancelOrder(String orderId);
    OrderResponse matchOrder(String orderId);
    OrderResponse getOrder(String orderId);
}