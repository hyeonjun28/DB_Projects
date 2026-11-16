WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK

-- 조회용. 실제 대여 시에는 SP_CREATE_RENTAL이 상태를 다시 확인한다.
CREATE OR REPLACE PROCEDURE sp_check_equipment_available (
    p_equipment_id IN 장비.장비번호%TYPE,
    p_available OUT VARCHAR2
) AS
    v_status 장비.장비_상태%TYPE;
BEGIN
    SELECT 장비_상태 INTO v_status FROM 장비 WHERE 장비번호 = p_equipment_id;
    p_available := CASE WHEN v_status = '대여가능' THEN 'Y' ELSE 'N' END;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20020, '장비를 찾을 수 없습니다.');
END;
/
SHOW ERRORS PROCEDURE sp_check_equipment_available

-- 트랜잭션의 COMMIT/ROLLBACK은 호출자가 수행한다.
CREATE OR REPLACE PROCEDURE sp_create_rental (
    p_equipment_id IN 장비.장비번호%TYPE,
    p_member_id IN 일반회원.아이디%TYPE,
    p_rental_id OUT 대여_내역.대여번호%TYPE
) AS
    v_status 장비.장비_상태%TYPE;
    v_rate 장비.시간당_대여료%TYPE;
BEGIN
    SELECT 장비_상태, 시간당_대여료 INTO v_status, v_rate
    FROM 장비 WHERE 장비번호 = p_equipment_id FOR UPDATE;

    IF v_status <> '대여가능' THEN
        RAISE_APPLICATION_ERROR(-20010, '대여 가능한 장비가 아닙니다.');
    END IF;

    INSERT INTO 대여_내역 (장비번호, 일반회원_아이디, 시간당_대여료)
    VALUES (p_equipment_id, p_member_id, v_rate)
    RETURNING 대여번호 INTO p_rental_id;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20020, '장비를 찾을 수 없습니다.');
END;
/
SHOW ERRORS PROCEDURE sp_create_rental

CREATE OR REPLACE PROCEDURE sp_return_rental (
    p_rental_id IN 대여_내역.대여번호%TYPE,
    p_fee OUT 대여_내역.최종_요금%TYPE
) AS
    v_start 대여_내역.대여_일시%TYPE;
    v_return 대여_내역.반납_일시%TYPE;
    v_rate 대여_내역.시간당_대여료%TYPE;
    v_now DATE;
    v_fee 대여_내역.최종_요금%TYPE;
BEGIN
    SELECT 대여_일시, 반납_일시, 시간당_대여료 INTO v_start, v_return, v_rate
    FROM 대여_내역 WHERE 대여번호 = p_rental_id FOR UPDATE;

    IF v_return IS NOT NULL THEN
        RAISE_APPLICATION_ERROR(-20021, '이미 반납된 대여입니다.');
    END IF;

    v_now := SYSDATE;
    IF v_now < v_start THEN
        RAISE_APPLICATION_ERROR(-20022, '반납 시각이 대여 시각보다 빠릅니다.');
    END IF;

    -- DATE 차이는 일 단위다. 경과 초를 정수화한 뒤 시간 단위로 올린다.
    v_fee := GREATEST(1, CEIL(ROUND((v_now - v_start) * 86400) / 3600)) * v_rate;

    UPDATE 대여_내역 SET 반납_일시 = v_now, 최종_요금 = v_fee
    WHERE 대여번호 = p_rental_id;
    p_fee := v_fee;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20023, '대여 내역을 찾을 수 없습니다.');
END;
/
SHOW ERRORS PROCEDURE sp_return_rental

DECLARE
    v_valid NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_valid
    FROM user_objects
    WHERE object_name IN ('SP_CHECK_EQUIPMENT_AVAILABLE', 'SP_CREATE_RENTAL', 'SP_RETURN_RENTAL')
      AND object_type = 'PROCEDURE' AND status = 'VALID';
    IF v_valid <> 3 THEN
        RAISE_APPLICATION_ERROR(-20029, '대여 프로시저 컴파일을 확인하세요.');
    END IF;
END;
/
