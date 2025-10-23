package com.ataCase.service;

import com.ataCase.exception.BusinessException;
import com.ataCase.model.dto.request.OrderCreateRequest;
import com.ataCase.model.dto.response.OrderResponse;
import com.ataCase.model.entity.Asset;
import com.ataCase.model.enums.OrderSide;
import com.ataCase.model.enums.OrderStatus;
import com.ataCase.repository.AssetRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class OrderServiceTests {

    @Autowired
    private OrderService orderService;
    @Autowired
    private AssetRepository assetRepository;

    private static final String USER = "testuser";

    @BeforeEach
    void setup() {
        assetRepository.deleteAll();

        assetRepository.save(Asset.builder()
                .customerId(USER)
                .assetName("TRY")
                .size(new BigDecimal("10000"))
                .usableSize(new BigDecimal("10000"))
                .build());
        assetRepository.save(Asset.builder()
                .customerId(USER)
                .assetName("ASELS")
                .size(new BigDecimal("500"))
                .usableSize(new BigDecimal("500"))
                .build());
    }

    @Test
    void createBuyOrder_success() {
        OrderCreateRequest req = baseBuy();
        OrderResponse resp = orderService.createOrder(req);
        assertNotNull(resp.getId());
        assertEquals(OrderSide.BUY, resp.getSide());
        assertEquals(OrderStatus.PENDING, resp.getStatus());
    }

    @Test
    void createBuyOrder_insufficientTry() {
        OrderCreateRequest req = baseBuy();
        req.setSize(new BigDecimal("100000"));
        req.setPrice(new BigDecimal("50"));
        assertThrows(BusinessException.class, () -> orderService.createOrder(req));
    }

    @Test
    void createSellOrder_insufficientAsset() {
        OrderCreateRequest req = new OrderCreateRequest();
        req.setCustomerId(USER);
        req.setAssetName("ASELS");
        req.setSide(OrderSide.SELL);
        req.setSize(new BigDecimal("999999"));
        req.setPrice(new BigDecimal("5"));
        assertThrows(BusinessException.class, () -> orderService.createOrder(req));
    }

    @Test
    void cancelPendingBuyOrder_refundsTry() {
        OrderCreateRequest req = baseBuy();
        req.setSize(new BigDecimal("10"));
        req.setPrice(new BigDecimal("5"));
        BigDecimal cost = req.getSize().multiply(req.getPrice());
        OrderResponse created = orderService.createOrder(req);
        Asset tryAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(USER, "TRY").orElseThrow();
        BigDecimal afterReservation = tryAsset.getUsableSize();
        assertEquals(0, afterReservation.compareTo(new BigDecimal("10000").subtract(cost)));
        orderService.cancelOrder(created.getId());
        Asset tryAfterCancel = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(USER, "TRY").orElseThrow();
        assertEquals(0, tryAfterCancel.getUsableSize().compareTo(new BigDecimal("10000")));
    }

    @Test
    void cancelPendingSellOrder_refundsAssetUsable() {
        OrderCreateRequest req = new OrderCreateRequest();
        req.setCustomerId(USER);
        req.setAssetName("ASELS");
        req.setSide(OrderSide.SELL);
        req.setSize(new BigDecimal("15"));
        req.setPrice(new BigDecimal("7"));
        OrderResponse created = orderService.createOrder(req);
        Asset aselsAfterReserve = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(USER, "ASELS").orElseThrow();
        assertEquals(0, aselsAfterReserve.getUsableSize().compareTo(new BigDecimal("485")));
        orderService.cancelOrder(created.getId());
        Asset aselsAfterCancel = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(USER, "ASELS").orElseThrow();
        assertEquals(0, aselsAfterCancel.getUsableSize().compareTo(new BigDecimal("500")));
    }

    @Test
    void matchBuyOrder_updatesTargetAsset() {
        OrderCreateRequest req = baseBuy();
        req.setSize(new BigDecimal("10"));
        req.setPrice(new BigDecimal("5"));
        OrderResponse created = orderService.createOrder(req);
        orderService.matchOrder(created.getId());
        OrderResponse matched = orderService.getOrder(created.getId());
        assertEquals(OrderStatus.MATCHED, matched.getStatus());
        Asset asset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(USER, "ASELS").orElseThrow();
        assertTrue(asset.getSize().compareTo(new BigDecimal("510")) >= 0);
    }

    @Test
    void matchSellOrder_updatesTryBalances() {
        OrderCreateRequest req = new OrderCreateRequest();
        req.setCustomerId(USER);
        req.setAssetName("ASELS");
        req.setSide(OrderSide.SELL);
        req.setSize(new BigDecimal("20"));
        req.setPrice(new BigDecimal("3"));
        BigDecimal proceeds = req.getSize().multiply(req.getPrice());
        OrderResponse created = orderService.createOrder(req);
        Asset asels = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(USER, "ASELS").orElseThrow();
        assertEquals(0, asels.getUsableSize().compareTo(new BigDecimal("480")));
        orderService.matchOrder(created.getId());
        OrderResponse matched = orderService.getOrder(created.getId());
        assertEquals(OrderStatus.MATCHED, matched.getStatus());
        Asset tryAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(USER, "TRY").orElseThrow();
        assertTrue(tryAsset.getUsableSize().compareTo(new BigDecimal("10000").add(proceeds)) >= 0);
    }

    private OrderCreateRequest baseBuy() {
        OrderCreateRequest req = new OrderCreateRequest();
        req.setCustomerId(USER);
        req.setAssetName("ASELS");
        req.setSide(OrderSide.BUY);
        req.setSize(new BigDecimal("5"));
        req.setPrice(new BigDecimal("10"));
        return req;
    }
}
