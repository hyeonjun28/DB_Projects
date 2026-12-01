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

WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK
-- 강의 06의 명시적 커서 OPEN → FETCH → EXIT WHEN → CLOSE와 조건 분기를 적용한다.
-- JDBC는 CSV를 setString으로 전달한다. 예: '1,2'
-- 기존 단건 프로시저는 유지한다. 일괄 작업 실패 시 이번 호출만 취소한다.
-- 성공 시 최종 COMMIT/ROLLBACK은 JDBC 호출자 책임이다.

CREATE OR REPLACE PROCEDURE sp_create_rentals (
    p_equipment_ids IN VARCHAR2,
    p_member_id IN 일반회원.아이디%TYPE,
    p_rental_ids OUT VARCHAR2,
    p_hourly_total OUT NUMBER
) AS
    CURSOR c_ids IS
        SELECT TO_NUMBER(REGEXP_SUBSTR(p_equipment_ids, '[0-9]+', 1, LEVEL)) AS id
        FROM dual CONNECT BY LEVEL <= REGEXP_COUNT(p_equipment_ids, ',') + 1
        ORDER BY id;
    v_id NUMBER;
    v_previous NUMBER;
    v_rental_id NUMBER;
    v_rate NUMBER;
    v_member 일반회원.아이디%TYPE;
    v_status 장비.장비_상태%TYPE;
    v_ids VARCHAR2(4000);
    v_total NUMBER := 0;
BEGIN
    SAVEPOINT create_rentals_start;
    IF p_equipment_ids IS NULL OR LENGTH(p_equipment_ids) > 1299
       OR NOT REGEXP_LIKE(p_equipment_ids, '^[1-9][0-9]{0,11}(,[1-9][0-9]{0,11})*$')
       OR REGEXP_COUNT(p_equipment_ids, ',') >= 100 THEN
        RAISE_APPLICATION_ERROR(-20030, '장비번호는 최대 100개의 양의 정수를 쉼표로 구분하세요.');
    END IF;

    BEGIN
        SELECT 아이디 INTO v_member FROM 일반회원 WHERE 아이디 = p_member_id;
    EXCEPTION WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20031, '회원을 찾을 수 없습니다.');
    END;

    OPEN c_ids;
    LOOP
        FETCH c_ids INTO v_id;
        EXIT WHEN c_ids%NOTFOUND;
        IF v_previous = v_id THEN
            RAISE_APPLICATION_ERROR(-20032, '같은 장비번호를 중복 입력했습니다.');
        END IF;
        v_previous := v_id;

        BEGIN
            -- 모든 일괄 대여는 번호 순으로 잠가 역순 요청 간 교착을 피한다.
            SELECT 시간당_대여료, 장비_상태 INTO v_rate, v_status
            FROM 장비 WHERE 장비번호 = v_id FOR UPDATE;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20020, '장비를 찾을 수 없습니다: ' || v_id);
        END;
        IF v_status <> '대여가능' THEN
            RAISE_APPLICATION_ERROR(-20010, '대여할 수 없는 장비입니다: ' || v_id);
        END IF;

        sp_create_rental(v_id, p_member_id, v_rental_id);
        v_ids := CASE WHEN v_ids IS NULL THEN TO_CHAR(v_rental_id)
                      ELSE v_ids || ',' || TO_CHAR(v_rental_id) END;
        v_total := v_total + v_rate;
    END LOOP;
    CLOSE c_ids;
    p_rental_ids := v_ids;
    p_hourly_total := v_total;
EXCEPTION WHEN OTHERS THEN
    IF c_ids%ISOPEN THEN CLOSE c_ids; END IF;
    ROLLBACK TO create_rentals_start;
    RAISE;
END;
/
SHOW ERRORS PROCEDURE sp_create_rentals

CREATE OR REPLACE PROCEDURE sp_return_rentals (
    p_rental_ids IN VARCHAR2,
    p_member_id IN 일반회원.아이디%TYPE,
    p_total_fee OUT NUMBER
) AS
    CURSOR c_ids IS
        SELECT TO_NUMBER(REGEXP_SUBSTR(p_rental_ids, '[0-9]+', 1, LEVEL)) AS id
        FROM dual CONNECT BY LEVEL <= REGEXP_COUNT(p_rental_ids, ',') + 1
        ORDER BY id;
    v_id NUMBER;
    v_previous NUMBER;
    v_member 일반회원.아이디%TYPE;
    v_returned 대여_내역.반납_일시%TYPE;
    v_fee NUMBER;
    v_total NUMBER := 0;
BEGIN
    SAVEPOINT return_rentals_start;
    IF p_rental_ids IS NULL OR LENGTH(p_rental_ids) > 1299
       OR NOT REGEXP_LIKE(p_rental_ids, '^[1-9][0-9]{0,11}(,[1-9][0-9]{0,11})*$')
       OR REGEXP_COUNT(p_rental_ids, ',') >= 100 THEN
        RAISE_APPLICATION_ERROR(-20033, '대여번호는 최대 100개의 양의 정수를 쉼표로 구분하세요.');
    END IF;
    IF p_member_id IS NULL THEN
        RAISE_APPLICATION_ERROR(-20031, '회원 아이디를 입력하세요.');
    END IF;

    OPEN c_ids;
    LOOP
        FETCH c_ids INTO v_id;
        EXIT WHEN c_ids%NOTFOUND;
        IF v_previous = v_id THEN
            RAISE_APPLICATION_ERROR(-20034, '같은 대여번호를 중복 입력했습니다.');
        END IF;
        v_previous := v_id;

        BEGIN
            SELECT 일반회원_아이디, 반납_일시 INTO v_member, v_returned
            FROM 대여_내역 WHERE 대여번호 = v_id FOR UPDATE;
        EXCEPTION WHEN NO_DATA_FOUND THEN
            RAISE_APPLICATION_ERROR(-20023, '대여 내역을 찾을 수 없습니다: ' || v_id);
        END;
        IF v_member <> p_member_id THEN
            RAISE_APPLICATION_ERROR(-20035, '다른 회원의 대여 내역입니다.');
        ELSIF v_returned IS NOT NULL THEN
            RAISE_APPLICATION_ERROR(-20021, '이미 반납된 대여입니다: ' || v_id);
        END IF;

        sp_return_rental(v_id, v_fee);
        v_total := v_total + v_fee;
    END LOOP;
    CLOSE c_ids;
    p_total_fee := v_total;
EXCEPTION WHEN OTHERS THEN
    IF c_ids%ISOPEN THEN CLOSE c_ids; END IF;
    ROLLBACK TO return_rentals_start;
    RAISE;
END;
/
SHOW ERRORS PROCEDURE sp_return_rentals
DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count FROM user_objects
    WHERE object_name IN ('SP_CREATE_RENTALS','SP_RETURN_RENTALS')
      AND object_type='PROCEDURE' AND status='VALID';
    IF v_count <> 2 THEN
        RAISE_APPLICATION_ERROR(-20036, '일괄 프로시저 컴파일 실패');
    END IF;
END;
/

-- 강의 06 커서 예제 응용. 날짜별 전 스팟을 순회하고 관측을 집계·판정·저장한다.
-- 파고 기준은 수업 시연용 입력값이다. 실제 해양 안전 판단 기준으로 사용하지 않는다.
CREATE OR REPLACE PROCEDURE sp_assess_wave_safety (
    p_date IN DATE,
    p_attention_height IN NUMBER,
    p_danger_height IN NUMBER,
    p_processed_count OUT NUMBER,
    p_danger_count OUT NUMBER
) AS
    CURSOR c_spots IS SELECT 스팟명 FROM 서핑스팟 ORDER BY 스팟명;
    v_spot 서핑스팟.스팟명%TYPE;
    v_locked_spot 서핑스팟.스팟명%TYPE;
    v_day DATE;
    v_count NUMBER;
    v_avg NUMBER;
    v_max NUMBER;
    v_period NUMBER;
    v_status 파도_안전_판정.안전_상태%TYPE;
    v_processed NUMBER := 0;
    v_danger NUMBER := 0;
BEGIN
    SAVEPOINT wave_assess_start;
    IF p_date IS NULL OR TRUNC(p_date)>TRUNC(SYSDATE) THEN
        RAISE_APPLICATION_ERROR(-20040,'오늘 또는 과거의 관측 날짜를 입력하세요.');
    END IF;
    IF p_attention_height IS NULL OR p_danger_height IS NULL
       OR p_attention_height<=0 OR p_danger_height<=p_attention_height
       OR p_danger_height>999.99
       OR p_attention_height<>ROUND(p_attention_height,2)
       OR p_danger_height<>ROUND(p_danger_height,2) THEN
        RAISE_APPLICATION_ERROR(-20041,'파고 기준은 0<주의<위험<=999.99인 소수 둘째 자리 값이어야 합니다.');
    END IF;
    v_day:=TRUNC(p_date);
    OPEN c_spots;
    LOOP
        FETCH c_spots INTO v_spot;
        EXIT WHEN c_spots%NOTFOUND;
        -- 스팟 순서대로 잠근 뒤 집계하여 동시 판정 시 중복 생성·덮어쓰기를 방지한다.
        SELECT 스팟명 INTO v_locked_spot FROM 서핑스팟
        WHERE 스팟명=v_spot FOR UPDATE;
        SELECT COUNT(*),ROUND(AVG(파고_m),2),MAX(파고_m),ROUND(AVG(파주기_초),2)
        INTO v_count,v_avg,v_max,v_period
        FROM 파도_관측
        WHERE 스팟명=v_spot AND 관측_일시>=v_day AND 관측_일시<v_day+1
          AND 관측_일시<=SYSDATE;

        IF v_count=0 THEN
            v_status:='관측없음';
        ELSIF v_max>=p_danger_height THEN
            v_status:='위험';
            v_danger:=v_danger+1;
        ELSIF v_max>=p_attention_height THEN
            v_status:='주의';
        ELSE
            v_status:='정상';
        END IF;

        MERGE INTO 파도_안전_판정 target
        USING (SELECT v_spot AS 스팟명,v_day AS 관측일 FROM dual) source
        ON (target.스팟명=source.스팟명 AND target.관측일=source.관측일)
        WHEN MATCHED THEN UPDATE SET
            target.관측_건수=v_count,target.평균_파고_m=v_avg,
            target.최대_파고_m=v_max,target.평균_파주기_초=v_period,
            target.안전_상태=v_status,target.주의_기준_m=p_attention_height,
            target.위험_기준_m=p_danger_height,target.갱신_일시=SYSTIMESTAMP
        WHEN NOT MATCHED THEN INSERT (
            스팟명,관측일,관측_건수,평균_파고_m,최대_파고_m,평균_파주기_초,
            안전_상태,주의_기준_m,위험_기준_m
        ) VALUES (
            v_spot,v_day,v_count,v_avg,v_max,v_period,
            v_status,p_attention_height,p_danger_height
        );
        v_processed:=v_processed+1;
    END LOOP;
    CLOSE c_spots;
    p_processed_count:=v_processed;
    p_danger_count:=v_danger;
EXCEPTION WHEN OTHERS THEN
    IF c_spots%ISOPEN THEN CLOSE c_spots; END IF;
    ROLLBACK TO wave_assess_start;
    RAISE;
END;
/
SHOW ERRORS PROCEDURE sp_assess_wave_safety

DECLARE
    v_count NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_count FROM user_objects
    WHERE object_type='PROCEDURE' AND status='VALID'
      AND object_name IN ('SP_CHECK_EQUIPMENT_AVAILABLE','SP_CREATE_RENTAL','SP_RETURN_RENTAL',
                          'SP_CREATE_RENTALS','SP_RETURN_RENTALS','SP_ASSESS_WAVE_SAFETY');
    IF v_count<>6 THEN
        RAISE_APPLICATION_ERROR(-20048,'대여·반납·파도 판정 프로시저 컴파일 실패');
    END IF;
END;
/
