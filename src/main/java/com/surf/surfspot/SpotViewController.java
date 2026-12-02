
package com.surf.surfspot;

import com.surf.surfspot.service.SpotService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.Map;

@Controller
public class SpotViewController {

    private final SpotService spotService;

    public SpotViewController(SpotService spotService) {
        this.spotService = spotService;
    }

    @GetMapping({"/spots", "/spots-view"})
    public String showSpots(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String regionType,
            @RequestParam(required = false) String seabed,
            @RequestParam(required = false) Double minDepth,
            @RequestParam(required = false) Double maxDepth,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) Double minWave,
            Model model
    ) {
        LocalDate selectedDate = parseDate(date);
        model.addAttribute("spots", spotService.searchSpots(
                keyword,
                regionType,
                seabed,
                minDepth,
                maxDepth,
                selectedDate,
                minWave
        ));

        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedRegionType", regionType);
        model.addAttribute("selectedSeabed", seabed);
        model.addAttribute("minDepth", minDepth);
        model.addAttribute("maxDepth", maxDepth);
        model.addAttribute("selectedDate", date);
        model.addAttribute("minWave", minWave);
        model.addAttribute("regionTypes", spotService.getRegionTypes());
        model.addAttribute("seabeds", spotService.getSeabeds());

        return "spot/list";
    }

    @GetMapping("/spots/{name}")
    public String showSpotDetail(
            @PathVariable String name,
            @RequestParam(required = false) String date,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false) Double minWave,
            Model model
    ) {
        if ((from == null || from.isBlank()) && (to == null || to.isBlank())
                && date != null && !date.isBlank()) {
            from = date;
            to = date;
        }

        LocalDate fromDate = parseDate(from);
        LocalDate toDate = parseDate(to);
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "시작 날짜는 종료 날짜보다 늦을 수 없습니다.");
        }
        if (minWave != null && minWave < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "최소 파고는 0 이상이어야 합니다.");
        }

        var spot = spotService.findSpotByName(name);
        if (spot == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "서핑 스팟을 찾을 수 없습니다.");
        }

        Map<String, Object> spotView = new LinkedHashMap<>(spot);
        Object spotName = spot.get("스팟명");
        spotView.put("name", spotName);
        spotView.put("region", spot.get("지역_특성"));
        // 상세 화면의 경로 변수는 ID 컬럼이 아니라 스팟명입니다.
        spotView.put("spotId", spotName);

        model.addAttribute("spot", spotView);
        model.addAttribute("waves", spotService.findWaveObservations(name, fromDate, toDate, minWave));
        model.addAttribute("from", fromDate == null ? null : fromDate.toString());
        model.addAttribute("to", toDate == null ? null : toDate.toString());
        model.addAttribute("minWave", minWave);
        model.addAttribute("selectedDate",
                fromDate != null && fromDate.equals(toDate) ? fromDate.toString() : null);
        return "spot/detail";
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (DateTimeParseException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "날짜 형식은 YYYY-MM-DD여야 합니다.", e);
        }
    }
}
