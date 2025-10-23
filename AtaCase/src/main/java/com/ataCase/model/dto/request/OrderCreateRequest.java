package com.ataCase.model.dto.request;

import com.ataCase.model.enums.OrderSide;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderCreateRequest {
    @NotBlank
    private String customerId;
    @NotBlank
    private String assetName;
    @NotNull
    private OrderSide side;
    @NotNull
    @DecimalMin(value = "0.0001")
    private BigDecimal size;
    @NotNull
    @DecimalMin(value = "0.0001")
    private BigDecimal price;
}