package com.surf.surfspot.service;

import com.surf.surfspot.repository.RentalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class RentalService {

    private final RentalRepository rentalRepository;

    public RentalService(RentalRepository rentalRepository) {
        this.rentalRepository = rentalRepository;
    }

    @Transactional
    public RentalCreated createRental(long equipmentId, String memberId) {
        if (equipmentId <= 0) {
            throw new IllegalArgumentException("장비 번호는 양의 정수여야 합니다.");
        }
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("회원 아이디를 입력해 주세요.");
        }

        long rentalId = rentalRepository.createRental(equipmentId, memberId.trim());
        String equipmentName = rentalRepository.findEquipmentName(equipmentId);
        return new RentalCreated(rentalId, equipmentName);
    }

    @Transactional
    public RentalReturn returnRental(long rentalId) {
        if (rentalId <= 0) {
            throw new IllegalArgumentException("대여 번호는 양의 정수여야 합니다.");
        }

        BigDecimal fee = rentalRepository.returnRental(rentalId);
        String equipmentName = rentalRepository.findRentalEquipmentName(rentalId);
        List<Map<String, Object>> activeRentals = rentalRepository.findActiveRentals();
        return new RentalReturn(rentalId, equipmentName, fee, activeRentals);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getActiveRentals() {
        return rentalRepository.findActiveRentals();
    }

    public record RentalCreated(long rentalId, String equipmentName) {
    }

    public record RentalReturn(
            long rentalId,
            String equipmentName,
            BigDecimal fee,
            List<Map<String, Object>> activeRentals
    ) {
    }
}
