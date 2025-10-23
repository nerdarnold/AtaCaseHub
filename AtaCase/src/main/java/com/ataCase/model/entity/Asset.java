package com.ataCase.model.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "assets", uniqueConstraints = {@UniqueConstraint(columnNames = {"customerId","assetName"})})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    private String customerId;
    private String assetName;

    private BigDecimal size;
    private BigDecimal usableSize;

    @Version
    private Long version;
}