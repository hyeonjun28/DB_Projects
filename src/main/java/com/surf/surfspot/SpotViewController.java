
package com.surf.surfspot;

import com.surf.surfspot.service.SpotService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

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
            Model model
    ) {
        // 입력된 조건으로 Oracle DB 검색
        model.addAttribute("spots", spotService.searchSpots(
                keyword,
                regionType,
                seabed,
                minDepth,
                maxDepth
        ));

        model.addAttribute("regionTypes", spotService.getRegionTypes());
        model.addAttribute("seabeds", spotService.getSeabeds());

        return "spot/list";
    }
}
