
package com.surf.surfspot;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;
import java.util.Map;

@Controller
public class SpotViewController {

    private final JdbcTemplate jdbcTemplate;

    public SpotViewController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/spots-view")
    public String showSpots(Model model) {

        String sql = """
                SELECT "스팟명", "지역_특성", "해저_지형", "수심"
                FROM "서핑스팟"
                ORDER BY "스팟명"
                """;

        List<Map<String, Object>> spots =
                jdbcTemplate.queryForList(sql);

        model.addAttribute("spots", spots);

        return "spot/spots";
    }
}
