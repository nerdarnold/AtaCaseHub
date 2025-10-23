package com.ataCase.repository;

import com.ataCase.model.entity.Asset;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface AssetRepository extends JpaRepository<Asset, String> {
    List<Asset> findByCustomerId(String customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Asset> findByCustomerIdAndAssetNameIgnoreCase(String customerId, String assetName);}