-- 04 적용 후 시연용 DB에서 한 번 실행. ZIP의 02_데이터입력.sql에 있는 키를 참조한다.
-- 파도·기상 값은 기능 확인을 위한 시연용 합성 데이터입니다.
SET DEFINE OFF
WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK

DECLARE
    v_equipment_id 장비.장비번호%TYPE;
BEGIN
    INSERT INTO 파도_관측 (스팟명, 관측_일시, 파고_m, 파주기_초, 풍속_mps, 풍향, 수온_c)
    VALUES ('기사문 해변_1', TO_DATE('2026-11-05 09:00', 'YYYY-MM-DD HH24:MI'), 0.85, 6.20, 3.50, 'NW', 17.50);

    INSERT INTO 파도_관측 (스팟명, 관측_일시, 파고_m, 파주기_초, 풍속_mps, 풍향, 수온_c)
    VALUES ('기사문 해변_1', TO_DATE('2026-11-06 09:00', 'YYYY-MM-DD HH24:MI'), 1.20, 7.10, 4.20, 'NE', 18.00);

    INSERT INTO 장비 (샵이름, 장비명, 장비_종류, 시간당_대여료)
    VALUES ('vero서프 1호점', '입문용 소프트탑', '서핑보드', 10000)
    RETURNING 장비번호 INTO v_equipment_id;

    INSERT INTO 장비 (샵이름, 장비명, 장비_종류, 시간당_대여료)
    VALUES ('vero서프 1호점', '풀슈트 M', '웻슈트', 5000);

    INSERT INTO 대여_내역 (장비번호, 일반회원_아이디, 대여_일시, 반납_일시, 시간당_대여료, 최종_요금)
    VALUES (
        v_equipment_id, 'user_1000',
        TO_DATE('2026-11-05 10:00', 'YYYY-MM-DD HH24:MI'),
        TO_DATE('2026-11-05 12:00', 'YYYY-MM-DD HH24:MI'),
        10000, 20000
    );
END;
/
COMMIT;
