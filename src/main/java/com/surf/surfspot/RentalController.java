package com.surf.surfspot;

import com.surf.surfspot.service.RentalAvailabilityService;
import com.surf.surfspot.service.RentalService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

@Controller
public class RentalController {

    private static final Logger log = LoggerFactory.getLogger(RentalController.class);

    private final RentalService rentalService;
    private final RentalAvailabilityService rentalAvailabilityService;

    public RentalController(
            RentalService rentalService,
            RentalAvailabilityService rentalAvailabilityService
    ) {
        this.rentalService = rentalService;
        this.rentalAvailabilityService = rentalAvailabilityService;
    }

    @GetMapping("/rentals")
    public String showRentalHistory(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String shopId,
            @RequestParam(required = false) String memberKeyword,
            @RequestParam(required = false) String status,
            Model model
    ) {
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("memberKeyword", memberKeyword);
        model.addAttribute("selectedShop", shopId);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("rentals", List.of());
        model.addAttribute("summary", defaultRentalHistorySummary());

        try {
            model.addAttribute("shops", rentalAvailabilityService.getShops());
        } catch (DataAccessException e) {
            log.warn("대여 내역 화면의 매장 목록 조회에 실패했습니다.", e);
            model.addAttribute("shops", List.of());
            model.addAttribute("errorMessage", "매장 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
            return "rental/history";
        }

        LocalDate fromDate;
        LocalDate toDate;
        try {
            fromDate = parseDate(from, "시작일");
            toDate = parseDate(to, "종료일");
            if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
                throw new IllegalArgumentException("시작일은 종료일보다 늦을 수 없습니다.");
            }
            if (status != null && !status.isBlank()
                    && !"대여중".equals(status) && !"반납완료".equals(status)) {
                throw new IllegalArgumentException("상태 조건이 올바르지 않습니다.");
            }
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "rental/history";
        }

        try {
            RentalService.RentalHistoryResult result = rentalService.searchRentalHistory(
                    fromDate, toDate, shopId, memberKeyword, status
            );
            model.addAttribute("rentals", result.rentals());
            model.addAttribute("summary", result.summary());
        } catch (DataAccessException e) {
            log.warn("대여 내역 조회에 실패했습니다.", e);
            model.addAttribute("errorMessage", "대여 내역을 조회하지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
        return "rental/history";
    }

    @GetMapping("/rentals/new")
    public String showRentalForm(Model model) {
        model.addAttribute("form", rentalForm(null, null, null, null));
        loadRegisterOptions(model, null);
        return "rental/register";
    }

    @GetMapping("/rentals/return")
    public String showReturnForm(Model model) {
        try {
            model.addAttribute("rentals", rentalService.getActiveRentals());
        } catch (DataAccessException e) {
            log.warn("현재 대여 중인 내역 조회에 실패했습니다.", e);
            model.addAttribute("rentals", List.of());
            model.addAttribute("errorMessage", "반납 대상 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
        return "rental/return";
    }

    @GetMapping("/rentals/stats")
    public String showEquipmentStatistics(
            @RequestParam(required = false) String shopId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) String minCount,
            Model model
    ) {
        model.addAttribute("shops", List.of());
        model.addAttribute("selectedShop", shopId);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("minCount", minCount);
        model.addAttribute("stats", List.of());
        model.addAttribute("reportSummary", defaultStatsSummary());
        model.addAttribute("maxCount", 0L);

        try {
            model.addAttribute("shops", rentalAvailabilityService.getShops());
        } catch (DataAccessException e) {
            log.warn("장비 실적 화면의 매장 목록 조회에 실패했습니다.", e);
            model.addAttribute("errorMessage", "매장 목록을 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
            return "rental/stats";
        }

        LocalDate fromDate;
        LocalDate toDate;
        Integer minimumCount;
        try {
            fromDate = parseDate(from, "시작일");
            toDate = parseDate(to, "종료일");
            minimumCount = parseMinimumCount(minCount);
            if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
                throw new IllegalArgumentException("시작일은 종료일보다 늦을 수 없습니다.");
            }
        } catch (IllegalArgumentException e) {
            model.addAttribute("errorMessage", e.getMessage());
            return "rental/stats";
        }

        try {
            RentalService.EquipmentStatsResult result = rentalService.getEquipmentStatistics(
                    shopId, fromDate, toDate, minimumCount
            );
            model.addAttribute("stats", result.stats());
            model.addAttribute("reportSummary", result.reportSummary());
            model.addAttribute("maxCount", result.maxCount());
        } catch (DataAccessException e) {
            log.warn("장비별 대여 실적 조회에 실패했습니다.", e);
            model.addAttribute("errorMessage", "장비별 대여 실적을 조회하지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }
        return "rental/stats";
    }

    @PostMapping("/rentals")
    public String createRental(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) String shopId,
            @RequestParam(required = false) String equipId,
            @RequestParam(required = false) String rentTime,
            Model model
    ) {
        Map<String, String> form = rentalForm(memberId, shopId, equipId, rentTime);
        model.addAttribute("form", form);
        if (!loadRegisterOptions(model, shopId)) {
            return "rental/register";
        }

        if (memberId == null || memberId.isBlank()) {
            model.addAttribute("errorMessage", "회원을 선택해 주세요.");
            return "rental/register";
        }
        Long equipmentId = parsePositiveId(equipId);
        if (equipmentId == null) {
            model.addAttribute("errorMessage", "장비 번호는 양의 정수로 입력해 주세요.");
            return "rental/register";
        }

        try {
            RentalService.RentalCreated created = rentalService.createRental(equipmentId, memberId);
            model.addAttribute("rentalResult", Map.of(
                    "rentalId", created.rentalId(),
                    "memberId", memberId.trim(),
                    "equipName", created.equipmentName()
            ));
            model.addAttribute("message",
                    "대여가 등록되었습니다. 대여 시각은 입력한 rentTime이 아니라 DB의 SYSDATE 기준입니다.");
        } catch (DataAccessException e) {
            log.warn("대여 등록 프로시저 호출에 실패했습니다. 장비 번호: {}", equipmentId, e);
            model.addAttribute("errorMessage", createRentalError(e));
        }
        return "rental/register";
    }

    @PostMapping("/rentals/{id}/return")
    public String returnRental(@PathVariable String id, Model model) {
        Long rentalId = parsePositiveId(id);
        if (rentalId == null) {
            model.addAttribute("errorMessage", "대여 번호는 양의 정수로 입력해 주세요.");
            model.addAttribute("rentals", safeActiveRentals());
            return "rental/return";
        }

        try {
            RentalService.RentalReturn returned = rentalService.returnRental(rentalId);
            model.addAttribute("returnResult", Map.of(
                    "rentalId", returned.rentalId(),
                    "equipName", returned.equipmentName(),
                    "hours", returned.hours(),
                    "fee", returned.fee()
            ));
            model.addAttribute("rentals", returned.activeRentals());
        } catch (DataAccessException e) {
            log.warn("반납 프로시저 호출에 실패했습니다. 대여 번호: {}", rentalId, e);
            model.addAttribute("errorMessage", returnRentalError(e));
            model.addAttribute("rentals", safeActiveRentals());
        }
        return "rental/return";
    }

    private boolean loadRegisterOptions(Model model, String shopId) {
        try {
            model.addAttribute("members", rentalAvailabilityService.getMembers());
            model.addAttribute("shops", rentalAvailabilityService.getShops());
            model.addAttribute("equipments", rentalAvailabilityService.getEquipments(shopId));
            return true;
        } catch (DataAccessException e) {
            log.warn("대여 등록 폼 선택 항목 조회에 실패했습니다.", e);
            model.addAttribute("members", new ArrayList<>());
            model.addAttribute("shops", new ArrayList<>());
            model.addAttribute("equipments", new ArrayList<>());
            model.addAttribute("errorMessage", "대여 등록 정보를 불러오지 못했습니다. 잠시 후 다시 시도해 주세요.");
            return false;
        }
    }

    private List<Map<String, Object>> safeActiveRentals() {
        try {
            return rentalService.getActiveRentals();
        } catch (DataAccessException e) {
            log.warn("현재 대여 중인 내역 조회에 실패했습니다.", e);
            return List.of();
        }
    }

    private Map<String, String> rentalForm(String memberId, String shopId, String equipId, String rentTime) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("memberId", memberId);
        form.put("shopId", shopId);
        form.put("equipId", equipId);
        form.put("rentTime", rentTime);
        return form;
    }

    private Long parsePositiveId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            long parsed = Long.parseLong(value.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private LocalDate parseDate(String value, String label) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(label + " 형식이 올바르지 않습니다.", e);
        }
    }

    private Integer parseMinimumCount(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            int count = Integer.parseInt(value.trim());
            if (count < 0) {
                throw new IllegalArgumentException("최소 대여 횟수는 0 이상이어야 합니다.");
            }
            return count;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("최소 대여 횟수는 정수로 입력해 주세요.", e);
        }
    }

    private Map<String, Object> defaultStatsSummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRentCount", 0L);
        summary.put("returnedCount", 0L);
        summary.put("totalSales", BigDecimal.ZERO);
        return summary;
    }

    private Map<String, Object> defaultRentalHistorySummary() {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalCount", 0L);
        summary.put("activeCount", 0L);
        summary.put("returnedCount", 0L);
        summary.put("totalFee", BigDecimal.ZERO);
        return summary;
    }

    private String createRentalError(DataAccessException error) {
        if (hasOracleErrorCode(error, 20010)) {
            return "현재 대여할 수 없는 장비입니다. 장비 상태를 다시 확인해 주세요.";
        }
        if (hasOracleErrorCode(error, 20020)) {
            return "선택한 장비를 찾을 수 없습니다.";
        }
        return "대여 등록에 실패했습니다. 입력 내용과 데이터베이스 상태를 확인해 주세요.";
    }

    private String returnRentalError(DataAccessException error) {
        if (hasOracleErrorCode(error, 20021)) {
            return "이미 반납 처리된 대여입니다.";
        }
        if (hasOracleErrorCode(error, 20022)) {
            return "대여 시각이 현재 시각보다 늦어 반납할 수 없습니다.";
        }
        if (hasOracleErrorCode(error, 20023)) {
            return "대여 내역을 찾을 수 없습니다.";
        }
        return "반납 처리에 실패했습니다. 잠시 후 다시 시도해 주세요.";
    }

    private boolean hasOracleErrorCode(Throwable error, int errorCode) {
        Throwable current = error;
        while (current != null) {
            if (current instanceof SQLException sqlException
                    && sqlException.getErrorCode() == errorCode) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
