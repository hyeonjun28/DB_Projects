
package com.surf.surfspot;

import com.surf.surfspot.service.SpotService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class DbTestController {

    private final SpotService spotService;

    public DbTestController(SpotService spotService) {
        this.spotService = spotService;
    }

    @GetMapping("/db-test")
    public String testDatabase() {
        int count = spotService.getSpotCount();

        return "Oracle DB 연결 성공! 서핑스팟 데이터: "
                + count + "건";
    }

    @GetMapping("/api/spots")
    public List<Map<String, Object>> getSpots() {
        return spotService.getAllSpots();
    }
}
