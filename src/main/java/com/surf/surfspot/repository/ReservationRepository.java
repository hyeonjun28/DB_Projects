
package com.surf.surfspot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class ReservationRepository {

    private final JdbcTemplate jdbcTemplate;

    public ReservationRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    // 예약 전체 목록 조회
    public List<Map<String, Object>> findAll() {
        String sql = """
                SELECT "예약번호",
                       "일반회원_아이디",
                       "프로그램_이름",
                       "예약_시작_일시",
                       "예약_종료_일시"
                FROM "예약_이용"
                ORDER BY "예약번호"
                """;

        return jdbcTemplate.queryForList(sql);
    }

    // 예약 전체 개수 조회
    public int count() {
        Integer result = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM \"예약_이용\"",
                Integer.class
        );

        return result == null ? 0 : result;
    }
}
