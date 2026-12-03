package com.surf.surfspot;

import com.surf.surfspot.service.RentalAvailabilityService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.sql.SQLException;

@Controller
public class RentalAvailabilityController {

    private static final Logger log = LoggerFactory.getLogger(RentalAvailabilityController.class);

    private final RentalAvailabilityService rentalAvailabilityService;

    public RentalAvailabilityController(RentalAvailabilityService rentalAvailabilityService) {
        this.rentalAvailabilityService = rentalAvailabilityService;
    }

    @PostMapping("/rentals/check")
    public String checkAvailability(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) String shopId,
            @RequestParam(required = false) String equipId,
            @RequestParam(required = false) String rentTime,
            Model model
    ) {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("memberId", memberId);
        form.put("shopId", shopId);
        form.put("equipId", equipId);
        form.put("rentTime", rentTime);
        model.addAttribute("form", form);

        if (!loadFormOptions(model, shopId)) {
            return "rental/register";
        }

        if (memberId == null || memberId.isBlank()) {
            model.addAttribute("errorMessage", "회원을 선택해 주세요.");
            return "rental/register";
        }

        if (equipId == null || equipId.isBlank()) {
            model.addAttribute("errorMessage", "장비를 선택해 주세요.");
            return "rental/register";
        }
        Long equipmentId = parseEquipmentId(equipId);
        if (equipmentId == null) {
            model.addAttribute("errorMessage", "장비 번호는 정수 형식으로 입력해 주세요.");
            return "rental/register";
        }
        if (equipmentId <= 0) {
            model.addAttribute("errorMessage", "장비 번호는 양의 정수여야 합니다.");
            return "rental/register";
        }

        try {
            boolean available = rentalAvailabilityService.isAvailable(equipmentId);
            model.addAttribute("message", available
                    ? "현재 대여할 수 있는 장비입니다."
                    : "현재 대여할 수 없는 장비입니다.");
        } catch (DataAccessException e) {
            log.warn("장비 대여 가능 여부 프로시저 호출에 실패했습니다. 장비 번호: {}", equipmentId, e);
            model.addAttribute("errorMessage", hasOracleErrorCode(e, 20020)
                    ? "선택한 장비를 찾을 수 없습니다."
                    : "대여 가능 여부를 확인하지 못했습니다. 잠시 후 다시 시도해 주세요.");
        }

        return "rental/register";
    }

    private Long parseEquipmentId(String equipId) {
        if (equipId == null || equipId.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(equipId.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private boolean loadFormOptions(Model model, String shopId) {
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
