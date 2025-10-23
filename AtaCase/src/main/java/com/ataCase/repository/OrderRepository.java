package com.ataCase.repository;

import com.ataCase.model.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface OrderRepository extends JpaRepository<Order, String> {
    List<Order> findByCustomerIdAndCreateDateBetween(String customerId, LocalDateTime start, LocalDateTime end);
}