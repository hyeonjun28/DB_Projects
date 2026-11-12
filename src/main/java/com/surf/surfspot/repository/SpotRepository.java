
package com.surf.surfspot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class SpotRepository {

    private final JdbcTemplate jdbcTemplate;

    public SpotRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 서핑스팟 전체 목록 조회
    public List<Map<String, Object>> findAll() {
        String sql = """
                SELECT "스팟명", "지역_특성", "해저_지형", "수심"
                FROM "서핑스팟"
                ORDER BY "스팟명"
                """;

        return jdbcTemplate.queryForList(sql);
    }

    // 서핑스팟 개수 조회
    public int count() {
        Integer result = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM \"서핑스팟\"",
                Integer.class
        );

        return result == null ? 0 : result;
    }
}
