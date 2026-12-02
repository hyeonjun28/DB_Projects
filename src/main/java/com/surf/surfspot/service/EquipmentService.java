package com.surf.surfspot.service;

import com.surf.surfspot.repository.EquipmentRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class EquipmentService {

    private final EquipmentRepository equipmentRepository;

    public EquipmentService(EquipmentRepository equipmentRepository) {
        this.equipmentRepository = equipmentRepository;
    }

    public List<Map<String, Object>> getShops() {
        return equipmentRepository.findShops();
    }

    public List<String> getTypes() {
        return equipmentRepository.findTypes();
    }

    public List<Map<String, Object>> search(
            String shopName,
            String type,
            String status,
            BigDecimal maxPrice,
            String keyword
    ) {
        return equipmentRepository.search(shopName, type, status, maxPrice, keyword);
    }
}
