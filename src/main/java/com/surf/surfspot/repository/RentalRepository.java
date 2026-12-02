package com.surf.surfspot.repository;

import org.springframework.jdbc.core.CallableStatementCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.sql.CallableStatement;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Repository
public class RentalRepository {

    private final JdbcTemplate jdbcTemplate;

    public RentalRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long createRental(long equipmentId, String memberId) {
        Long rentalId = jdbcTemplate.execute(connection -> {
            CallableStatement call = connection.prepareCall(
                    "{call SP_CREATE_RENTAL(?, ?, ?)}"
            );
            call.setLong(1, equipmentId);
            call.setString(2, memberId);
            call.registerOutParameter(3, Types.NUMERIC);
            return call;
        }, (CallableStatementCallback<Long>) call -> {
            call.execute();
            BigDecimal result = call.getBigDecimal(3);
            if (result == null) {
                throw new SQLException("SP_CREATE_RENTAL이 대여 번호를 반환하지 않았습니다.");
            }
            return result.longValueExact();
        });

        if (rentalId == null) {
            throw new IllegalStateException("대여 번호를 받지 못했습니다.");
        }
        return rentalId;
    }

    public BigDecimal returnRental(long rentalId) {
        BigDecimal fee = jdbcTemplate.execute(connection -> {
            CallableStatement call = connection.prepareCall(
                    "{call SP_RETURN_RENTAL(?, ?)}"
            );
            call.setLong(1, rentalId);
            call.registerOutParameter(2, Types.NUMERIC);
            return call;
        }, (CallableStatementCallback<BigDecimal>) call -> {
            call.execute();
            BigDecimal result = call.getBigDecimal(2);
            if (result == null) {
                throw new SQLException("SP_RETURN_RENTAL이 최종 요금을 반환하지 않았습니다.");
            }
            return result;
        });

        if (fee == null) {
            throw new IllegalStateException("최종 요금을 받지 못했습니다.");
        }
        return fee;
    }

    public String findEquipmentName(long equipmentId) {
        return jdbcTemplate.queryForObject(
                "SELECT \"장비명\" FROM \"장비\" WHERE \"장비번호\" = ?",
                String.class,
                equipmentId
        );
    }

    public String findRentalEquipmentName(long rentalId) {
        String sql = """
                SELECT e."장비명"
                FROM "대여_내역" r
                JOIN "장비" e ON e."장비번호" = r."장비번호"
                WHERE r."대여번호" = ?
                """;
        return jdbcTemplate.queryForObject(sql, String.class, rentalId);
    }

    public List<Map<String, Object>> findActiveRentals() {
        String sql = """
                SELECT r."대여번호" AS "rentalId",
                       m."이름" AS "memberName",
                       e."장비명" AS "equipName",
                       TO_CHAR(r."대여_일시", 'YYYY-MM-DD HH24:MI') AS "rentTime",
                       r."시간당_대여료" AS "pricePerHour"
                FROM "대여_내역" r
                JOIN "일반회원" m ON m."아이디" = r."일반회원_아이디"
                JOIN "장비" e ON e."장비번호" = r."장비번호"
                WHERE r."반납_일시" IS NULL
                ORDER BY r."대여_일시", r."대여번호"
                """;
        return jdbcTemplate.queryForList(sql);
    }

    public List<Map<String, Object>> findEquipmentStatistics(
            String shopId,
            LocalDate from,
            LocalDate to,
            Integer minCount
    ) {
        StringBuilder sql = new StringBuilder("""
                SELECT e."샵이름", e."장비번호", e."장비명",
                       COUNT(r."대여번호") AS 전체_대여_건수,
                       COUNT(r."반납_일시") AS 반납_완료_건수,
                       COUNT(r."대여번호") - COUNT(r."반납_일시") AS 대여중_건수,
                       NVL(SUM(r."최종_요금"), 0) AS 확정_대여_매출
                FROM "장비" e LEFT JOIN "대여_내역" r ON r."장비번호" = e."장비번호"
                """);
        List<Object> parameters = new ArrayList<>();

        // 기간 조건을 LEFT JOIN의 ON에 두어 대여 이력이 없는 장비도 계속 포함한다.
        if (from != null) {
            sql.append(" AND r.\"대여_일시\" >= ?");
            parameters.add(Date.valueOf(from));
        }
        if (to != null) {
            sql.append(" AND r.\"대여_일시\" < ?");
            parameters.add(Date.valueOf(to.plusDays(1)));
        }

        sql.append(" WHERE 1 = 1");
        if (shopId != null && !shopId.isBlank()) {
            sql.append(" AND e.\"샵이름\" = ?");
            parameters.add(shopId.trim());
        }
        sql.append(" GROUP BY e.\"샵이름\", e.\"장비번호\", e.\"장비명\"");
        if (minCount != null) {
            sql.append(" HAVING COUNT(r.\"대여번호\") >= ?");
            parameters.add(minCount);
        }
        sql.append(" ORDER BY e.\"샵이름\", 전체_대여_건수 DESC, e.\"장비번호\"");

        return jdbcTemplate.queryForList(sql.toString(), parameters.toArray());
    }
}
