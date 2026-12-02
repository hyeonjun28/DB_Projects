package com.surf.surfspot.service;

import com.surf.surfspot.repository.RentalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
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
        RentalRepository.RentalReturnDetails details =
                rentalRepository.findRentalReturnDetails(rentalId);
        List<Map<String, Object>> activeRentals = rentalRepository.findActiveRentals();
        return new RentalReturn(
                rentalId,
                details.equipmentName(),
                details.hours(),
                fee,
                activeRentals
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getActiveRentals() {
        return rentalRepository.findActiveRentals();
    }

    @Transactional(readOnly = true)
    public RentalHistoryResult searchRentalHistory(
            LocalDate from,
            LocalDate to,
            String shopId,
            String memberKeyword,
            String status
    ) {
        RentalRepository.RentalHistoryResult result = rentalRepository.searchRentalHistory(
                from, to, shopId, memberKeyword, status
        );
        return new RentalHistoryResult(result.rentals(), result.summary());
    }

    @Transactional(readOnly = true)
    public EquipmentStatsResult getEquipmentStatistics(
            String shopId,
            LocalDate from,
            LocalDate to,
            Integer minCount
    ) {
        List<Map<String, Object>> rows = rentalRepository.findEquipmentStatistics(
                shopId, from, to, minCount
        );
        List<Map<String, Object>> stats = new ArrayList<>();
        long totalRentCount = 0;
        long totalReturnedCount = 0;
        long maxCount = 0;
        BigDecimal totalSales = BigDecimal.ZERO;

        for (Map<String, Object> row : rows) {
            long rentCount = asLong(row.get("전체_대여_건수"));
            long returnedCount = asLong(row.get("반납_완료_건수"));
            long activeCount = asLong(row.get("대여중_건수"));
            BigDecimal sales = asBigDecimal(row.get("확정_대여_매출"));

            Map<String, Object> viewRow = new LinkedHashMap<>();
            viewRow.put("shopName", row.get("샵이름"));
            viewRow.put("equipName", row.get("장비명"));
            viewRow.put("rentCount", rentCount);
            viewRow.put("returnedCount", returnedCount);
            viewRow.put("activeCount", activeCount);
            viewRow.put("sales", sales);
            stats.add(viewRow);

            totalRentCount += rentCount;
            totalReturnedCount += returnedCount;
            totalSales = totalSales.add(sales);
            maxCount = Math.max(maxCount, rentCount);
        }

        Map<String, Object> reportSummary = new LinkedHashMap<>();
        reportSummary.put("totalRentCount", totalRentCount);
        reportSummary.put("returnedCount", totalReturnedCount);
        reportSummary.put("totalSales", totalSales);
        return new EquipmentStatsResult(stats, reportSummary, maxCount);
    }

    private long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }

    private BigDecimal asBigDecimal(Object value) {
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        return new BigDecimal(String.valueOf(value));
    }

    public record RentalCreated(long rentalId, String equipmentName) {
    }

    public record RentalReturn(
            long rentalId,
            String equipmentName,
            int hours,
            BigDecimal fee,
            List<Map<String, Object>> activeRentals
    ) {
    }

    public record EquipmentStatsResult(
            List<Map<String, Object>> stats,
            Map<String, Object> reportSummary,
            long maxCount
    ) {
    }

    public record RentalHistoryResult(
            List<Map<String, Object>> rentals,
            Map<String, Object> summary
    ) {
    }
}
