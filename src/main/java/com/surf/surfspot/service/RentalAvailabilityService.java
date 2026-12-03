package com.surf.surfspot.service;

import com.surf.surfspot.repository.RentalAvailabilityRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class RentalAvailabilityService {

    private final RentalAvailabilityRepository rentalAvailabilityRepository;
    private final EquipmentService equipmentService;

    public RentalAvailabilityService(
            RentalAvailabilityRepository rentalAvailabilityRepository,
            EquipmentService equipmentService
    ) {
        this.rentalAvailabilityRepository = rentalAvailabilityRepository;
        this.equipmentService = equipmentService;
    }

    public boolean isAvailable(long equipmentId) {
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("장비 번호는 양의 정수여야 합니다.");
        }
        return rentalAvailabilityRepository.checkEquipmentAvailable(equipmentId);
    }

    public List<Map<String, Object>> getMembers() {
        return rentalAvailabilityRepository.findMembers();
    }

    public List<Map<String, Object>> getShops() {
        return equipmentService.getShops();
    }

    public List<Map<String, Object>> getEquipments(String shopId) {
        return equipmentService.search(shopId, null, null, null, null);
    }
}
