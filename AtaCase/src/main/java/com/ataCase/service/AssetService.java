package com.ataCase.service;

import com.ataCase.model.entity.Asset;
import java.util.List;

public interface AssetService {
    List<Asset> listAssets(String customerId);
}