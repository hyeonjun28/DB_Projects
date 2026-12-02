package com.surf.surfspot.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.CallableStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Map;

@Repository
public class RentalAvailabilityRepository {

    private final JdbcTemplate jdbcTemplate;

    public RentalAvailabilityRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public boolean checkEquipmentAvailable(long equipmentId) {
        return jdbcTemplate.execute(connection -> {
            CallableStatement call = connection.prepareCall(
                    "{call SP_CHECK_EQUIPMENT_AVAILABLE(?, ?)}"
            );
            call.setLong(1, equipmentId);
            call.registerOutParameter(2, Types.VARCHAR);
            return call;
        }, (org.springframework.jdbc.core.CallableStatementCallback<Boolean>) call -> {
            call.execute();
            String result = call.getString(2);
            if ("Y".equals(result)) {
                return true;
            }
            if ("N".equals(result)) {
                return false;
            }
            throw new SQLException("SP_CHECK_EQUIPMENT_AVAILABLE이 예상하지 못한 값을 반환했습니다.");
        });
    }

    public List<Map<String, Object>> findMembers() {
        String sql = """
                SELECT "아이디" AS "memberId",
                       "이름" AS "name"
                FROM "일반회원"
                ORDER BY "이름", "아이디"
                """;
        return jdbcTemplate.queryForList(sql);
    }
}
