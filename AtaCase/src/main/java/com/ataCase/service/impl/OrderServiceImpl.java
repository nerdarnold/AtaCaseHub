package com.ataCase.service.impl;

import com.ataCase.exception.BusinessException;
import com.ataCase.model.dto.request.OrderCreateRequest;
import com.ataCase.model.dto.response.OrderResponse;
import com.ataCase.model.entity.Asset;
import com.ataCase.model.entity.Order;
import com.ataCase.model.enums.OrderSide;
import com.ataCase.model.enums.OrderStatus;
import com.ataCase.repository.AssetRepository;
import com.ataCase.repository.OrderRepository;
import com.ataCase.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final AssetRepository assetRepository;

    private static final String TRY_CODE = "TRY";
    private static final int SCALE = 4;

    @Override
    @Transactional
    public OrderResponse createOrder(OrderCreateRequest request) {
        validateRequest(request);

        Asset tryAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(request.getCustomerId(), TRY_CODE)
                .orElseThrow(() -> new BusinessException("TRY asset not found for customer"));

        if (request.getSide() == OrderSide.BUY) {
            BigDecimal totalCost = request.getPrice().multiply(request.getSize()).setScale(SCALE, RoundingMode.HALF_UP);
            if (tryAsset.getUsableSize().compareTo(totalCost) < 0)
                throw new BusinessException("Insufficient TRY usable balance");
            tryAsset.setUsableSize(tryAsset.getUsableSize().subtract(totalCost).setScale(SCALE, RoundingMode.HALF_UP));
            tryAsset.setSize(tryAsset.getSize().setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(tryAsset);
        } else {
            Asset assetToSell = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(request.getCustomerId(), request.getAssetName())
                    .orElseThrow(() -> new BusinessException("Asset to sell not found"));
            if (assetToSell.getUsableSize().compareTo(request.getSize()) < 0)
                throw new BusinessException("Insufficient asset usable size to sell");
            assetToSell.setUsableSize(assetToSell.getUsableSize().subtract(request.getSize()).setScale(SCALE, RoundingMode.HALF_UP));
            assetToSell.setSize(assetToSell.getSize().setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(assetToSell);
        }

        Order order = Order.builder()
                .customerId(request.getCustomerId())
                .assetName(request.getAssetName())
                .orderSide(request.getSide())
                .size(request.getSize().setScale(SCALE, RoundingMode.HALF_UP))
                .price(request.getPrice().setScale(SCALE, RoundingMode.HALF_UP))
                .status(OrderStatus.PENDING)
                .createDate(LocalDateTime.now())
                .build();
        orderRepository.save(order);
        return toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> listOrders(String customerId, LocalDateTime start, LocalDateTime end) {
        return orderRepository.findByCustomerIdAndCreateDateBetween(customerId, start, end)
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void cancelOrder(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found"));
        if (order.getStatus() != OrderStatus.PENDING)
            throw new BusinessException("Only PENDING orders can be canceled");

        if (order.getOrderSide() == OrderSide.BUY) {
            Asset tryAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(order.getCustomerId(), TRY_CODE)
                    .orElseThrow(() -> new BusinessException("TRY asset not found"));
            BigDecimal refund = order.getSize().multiply(order.getPrice()).setScale(SCALE, RoundingMode.HALF_UP);
            tryAsset.setUsableSize(tryAsset.getUsableSize().add(refund).setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(tryAsset);
        } else {
            Asset sellAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(order.getCustomerId(), order.getAssetName())
                    .orElseThrow(() -> new BusinessException("Asset not found"));
            sellAsset.setUsableSize(sellAsset.getUsableSize().add(order.getSize()).setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(sellAsset);
        }
        order.setStatus(OrderStatus.CANCELED);
        orderRepository.save(order);
    }

    @Override
    @Transactional
    public OrderResponse matchOrder(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found"));
        if (order.getStatus() != OrderStatus.PENDING)
            throw new BusinessException("Only PENDING orders can be matched");

        if (order.getOrderSide() == OrderSide.BUY) {
            Asset tryAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(order.getCustomerId(), TRY_CODE)
                    .orElseThrow(() -> new BusinessException("TRY asset not found"));
            BigDecimal totalCost = order.getPrice().multiply(order.getSize()).setScale(SCALE, RoundingMode.HALF_UP);
            if (tryAsset.getSize().compareTo(totalCost) < 0)
                throw new BusinessException("Insufficient TRY total size at match time");
            tryAsset.setSize(tryAsset.getSize().subtract(totalCost).setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(tryAsset);

            Asset target = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(order.getCustomerId(), order.getAssetName())
                    .orElseGet(() -> assetRepository.save(Asset.builder()
                            .customerId(order.getCustomerId())
                            .assetName(order.getAssetName())
                            .size(BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP))
                            .usableSize(BigDecimal.ZERO.setScale(SCALE, RoundingMode.HALF_UP))
                            .build()));
            target.setSize(target.getSize().add(order.getSize()).setScale(SCALE, RoundingMode.HALF_UP));
            target.setUsableSize(target.getUsableSize().add(order.getSize()).setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(target);
        } else {
            Asset sellAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(order.getCustomerId(), order.getAssetName())
                    .orElseThrow(() -> new BusinessException("Asset not found"));
            if (sellAsset.getSize().compareTo(order.getSize()) < 0)
                throw new BusinessException("Insufficient total asset size at match time");
            sellAsset.setSize(sellAsset.getSize().subtract(order.getSize()).setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(sellAsset);

            Asset tryAsset = assetRepository.findByCustomerIdAndAssetNameIgnoreCase(order.getCustomerId(), TRY_CODE)
                    .orElseThrow(() -> new BusinessException("TRY asset not found"));
            BigDecimal proceeds = order.getPrice().multiply(order.getSize()).setScale(SCALE, RoundingMode.HALF_UP);
            tryAsset.setSize(tryAsset.getSize().add(proceeds).setScale(SCALE, RoundingMode.HALF_UP));
            tryAsset.setUsableSize(tryAsset.getUsableSize().add(proceeds).setScale(SCALE, RoundingMode.HALF_UP));
            assetRepository.save(tryAsset);
        }
        order.setStatus(OrderStatus.MATCHED);
        orderRepository.save(order);
        return toResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new BusinessException("Order not found"));
        return toResponse(order);
    }

    private void validateRequest(OrderCreateRequest request) {
        if (request.getSize().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessException("Size must be positive");
        if (request.getPrice().compareTo(BigDecimal.ZERO) <= 0)
            throw new BusinessException("Price must be positive");
        if (TRY_CODE.equalsIgnoreCase(request.getAssetName()))
            throw new BusinessException("Asset name cannot be TRY for trading");
    }

    private OrderResponse toResponse(Order order) {
        OrderResponse res = new OrderResponse();
        res.setId(order.getId());
        res.setCustomerId(order.getCustomerId());
        res.setAssetName(order.getAssetName());
        res.setSide(order.getOrderSide());
        res.setSize(order.getSize());
        res.setPrice(order.getPrice());
        res.setStatus(order.getStatus());
        res.setCreateDate(order.getCreateDate());
        return res;
    }
}