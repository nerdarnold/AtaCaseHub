package com.ataCase.config;

import com.ataCase.model.entity.Asset;
import com.ataCase.repository.AssetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private final AssetRepository assetRepository;

    @Override
    @Transactional
    public void run(String... args) {

        if (assetRepository.findByCustomerIdAndAssetNameIgnoreCase("admin", "TRY").isEmpty()) {
            assetRepository.save(Asset.builder()
                    .customerId("admin")
                    .assetName("TRY")
                    .size(new BigDecimal("1000000"))
                    .usableSize(new BigDecimal("1000000"))
                    .build());
        }

        if (assetRepository.findByCustomerIdAndAssetNameIgnoreCase("customer1", "TRY").isEmpty()) {
            assetRepository.save(Asset.builder()
                    .customerId("customer1")
                    .assetName("TRY")
                    .size(new BigDecimal("50000"))
                    .usableSize(new BigDecimal("50000"))
                    .build());

            assetRepository.save(Asset.builder()
                    .customerId("customer1")
                    .assetName("ASELS")
                    .size(new BigDecimal("100"))
                    .usableSize(new BigDecimal("100"))
                    .build());
        }
    }
}
