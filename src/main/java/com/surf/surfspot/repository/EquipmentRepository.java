package com.surf.surfspot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class EquipmentRepository {

    private final JdbcTemplate jdbcTemplate;

    public EquipmentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Map<String, Object>> findShops() {
        String sql = """
                SELECT s."샵이름" AS "shopId",
                       s."샵이름" AS "name"
                FROM "서핑샵" s
                ORDER BY s."샵이름"
                """;

        return jdbcTemplate.queryForList(sql);
    }

    public List<String> findTypes() {
        String sql = """
                SELECT DISTINCT e."장비_종류"
                FROM "장비" e
                ORDER BY e."장비_종류"
                """;

        return jdbcTemplate.queryForList(sql, String.class);
    }

    public List<Map<String, Object>> search(
            String shopName,
            String type,
            String status,
            BigDecimal maxPrice,
            String keyword
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT e."장비번호" AS "equipId",
                       e."장비명" AS "name",
                       e."장비_종류" AS "type",
                       s."샵이름" AS "shopName",
                       s."샵이름" AS "shopId",
                       e."시간당_대여료" AS "pricePerHour",
                       e."장비_상태" AS "status"
                FROM "장비" e
                JOIN "서핑샵" s ON s."샵이름" = e."샵이름"
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();

        if (shopName != null && !shopName.isBlank()) {
            sql.append(" AND s.\"샵이름\" = ? ");
            params.add(shopName.trim());
        }

        if (type != null && !type.isBlank()) {
            sql.append(" AND e.\"장비_종류\" = ? ");
            params.add(type.trim());
        }

        if (status != null && !status.isBlank()) {
            sql.append(" AND e.\"장비_상태\" = ? ");
            params.add(status.trim());
        }

        if (maxPrice != null) {
            sql.append(" AND e.\"시간당_대여료\" <= ? ");
            params.add(maxPrice);
        }

        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND e.\"장비명\" LIKE ? ESCAPE '!' ");

            String escaped = keyword.trim()
                    .replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");
            params.add("%" + escaped + "%");
        }

        sql.append(" ORDER BY s.\"샵이름\", e.\"장비번호\" ");

        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }
}
