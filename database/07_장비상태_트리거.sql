WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK

CREATE OR REPLACE TRIGGER trg_rental_equipment_status
BEFORE INSERT OR UPDATE OF 반납_일시, 장비번호 OR DELETE ON 대여_내역
FOR EACH ROW
BEGIN
    IF INSERTING AND :NEW.반납_일시 IS NULL THEN
        UPDATE 장비
        SET 장비_상태 = '대여중'
        WHERE 장비번호 = :NEW.장비번호 AND 장비_상태 = '대여가능';

        IF SQL%ROWCOUNT = 0 THEN
            RAISE_APPLICATION_ERROR(-20010, '대여 가능한 장비가 아닙니다.');
        END IF;
    ELSIF UPDATING THEN
        IF :NEW.장비번호 <> :OLD.장비번호 THEN
            RAISE_APPLICATION_ERROR(-20011, '대여 내역의 장비는 변경할 수 없습니다.');
        ELSIF :OLD.반납_일시 IS NULL AND :NEW.반납_일시 IS NOT NULL THEN
            UPDATE 장비
            SET 장비_상태 = '대여가능'
            WHERE 장비번호 = :OLD.장비번호 AND 장비_상태 = '대여중';

            IF SQL%ROWCOUNT = 0 THEN
                RAISE_APPLICATION_ERROR(-20012, '장비 상태가 대여중이 아닙니다.');
            END IF;
        ELSIF :OLD.반납_일시 IS NOT NULL AND :NEW.반납_일시 IS NULL THEN
            RAISE_APPLICATION_ERROR(-20013, '반납 완료한 대여는 다시 열 수 없습니다.');
        END IF;
    ELSIF DELETING AND :OLD.반납_일시 IS NULL THEN
        RAISE_APPLICATION_ERROR(-20014, '진행 중인 대여는 반납 처리 후 삭제할 수 있습니다.');
    END IF;
END;
/
SHOW ERRORS TRIGGER trg_rental_equipment_status

DECLARE
    v_valid NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_valid
    FROM user_objects
    WHERE object_name = 'TRG_RENTAL_EQUIPMENT_STATUS'
      AND object_type = 'TRIGGER' AND status = 'VALID';
    IF v_valid <> 1 THEN
        RAISE_APPLICATION_ERROR(-20019, '장비 상태 트리거 컴파일을 확인하세요.');
    END IF;
END;
/
