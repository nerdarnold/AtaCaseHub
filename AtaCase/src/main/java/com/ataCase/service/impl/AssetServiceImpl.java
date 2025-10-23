package com.ataCase.service.impl;

import com.ataCase.model.entity.Asset;
import com.ataCase.repository.AssetRepository;
import com.ataCase.service.AssetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AssetServiceImpl implements AssetService {

    private final AssetRepository assetRepository;

    @Override
    public List<Asset> listAssets(String customerId) {
        return assetRepository.findByCustomerId(customerId);
    }
}