
package com.surf.surfspot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.sql.Date;
import java.time.LocalDate;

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

    // 사용자 입력 조건에 따른 서핑스팟 복합 검색
    public List<Map<String, Object>> searchSpots(
            String keyword,
            String regionType,
            String seabed,
            Double minDepth,
            Double maxDepth,
            LocalDate date,
            Double minWave
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT s."스팟명", s."지역_특성", s."해저_지형", s."수심"
                FROM "서핑스팟" s
                WHERE 1 = 1
                """);

        List<Object> params = new ArrayList<>();

        // 스팟명 검색
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND \"스팟명\" LIKE ? ESCAPE '!' ");

            String escaped = keyword.trim()
                    .replace("!", "!!")
                    .replace("%", "!%")
                    .replace("_", "!_");

            params.add("%" + escaped + "%");
        }

        // 지역 특성 검색
        if (regionType != null && !regionType.isBlank()) {
            sql.append(" AND \"지역_특성\" = ? ");
            params.add(regionType);
        }

        // 해저 지형 검색
        if (seabed != null && !seabed.isBlank()) {
            sql.append(" AND \"해저_지형\" = ? ");
            params.add(seabed);
        }

        // 최소 수심
        if (minDepth != null) {
            sql.append(" AND \"수심\" >= ? ");
            params.add(minDepth);
        }

        // 최대 수심
        if (maxDepth != null) {
            sql.append(" AND \"수심\" <= ? ");
            params.add(maxDepth);
        }

        if (date != null || minWave != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM \"파도_관측\" w WHERE w.\"스팟명\" = s.\"스팟명\" ");
            if (date != null) {
                sql.append(" AND w.\"관측_일시\" >= ? AND w.\"관측_일시\" < ? ");
                params.add(Date.valueOf(date));
                params.add(Date.valueOf(date.plusDays(1)));
            }
            if (minWave != null) {
                sql.append(" AND w.\"파고_m\" >= ? ");
                params.add(minWave);
            }
            sql.append(")");
        }

        sql.append(" ORDER BY s.\"스팟명\" ");

        return jdbcTemplate.queryForList(
                sql.toString(),
                params.toArray()
        );
    }

    // 지역 특성 선택 목록 조회
    public List<String> findRegionTypes() {
        String sql = """
                SELECT DISTINCT "지역_특성"
                FROM "서핑스팟"
                WHERE "지역_특성" IS NOT NULL
                ORDER BY "지역_특성"
                """;

        return jdbcTemplate.queryForList(sql, String.class);
    }

    // 해저 지형 선택 목록 조회
    public List<String> findSeabeds() {
        String sql = """
                SELECT DISTINCT "해저_지형"
                FROM "서핑스팟"
                WHERE "해저_지형" IS NOT NULL
                ORDER BY "해저_지형"
                """;

        return jdbcTemplate.queryForList(sql, String.class);
    }

    public Map<String, Object> findSpotByName(String name) {
        String sql = """
                SELECT "스팟명", "지역_특성", "해저_지형", "수심"
                FROM "서핑스팟"
                WHERE "스팟명" = ?
                """;
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql, name);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<Map<String, Object>> findWaveObservations(
            String spotName,
            LocalDate from,
            LocalDate to,
            Double minWave
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT w."스팟명" AS "spotName",
                       TO_CHAR(w."관측_일시", 'YYYY-MM-DD') AS "obsDate",
                       TO_CHAR(w."관측_일시", 'HH24:MI:SS') AS "obsTime",
                       w."파고_m" AS "waveHeight",
                       w."파주기_초" AS "wavePeriod",
                       w."풍속_mps" AS "windSpeed",
                       w."풍향" AS "windDir",
                       w."수온_c" AS "waterTemp"
                FROM "파도_관측" w
                WHERE w."스팟명" = ?
                """);
        List<Object> params = new ArrayList<>();
        params.add(spotName);

        if (from != null) {
            sql.append(" AND w.\"관측_일시\" >= ?");
            params.add(Date.valueOf(from));
        }
        if (to != null) {
            sql.append(" AND w.\"관측_일시\" < ?");
            params.add(Date.valueOf(to.plusDays(1)));
        }
        if (minWave != null) {
            sql.append(" AND w.\"파고_m\" >= ?");
            params.add(minWave);
        }

        sql.append(" ORDER BY w.\"스팟명\", w.\"관측_일시\"");
        return jdbcTemplate.queryForList(sql.toString(), params.toArray());
    }
}
