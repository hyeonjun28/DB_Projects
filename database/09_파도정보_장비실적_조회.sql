WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK

-- 날짜별 파도 정보. 보고 싶은 날짜로 바꾸어 실행한다.
WITH 조회조건 AS (
    SELECT DATE '2026-11-05' AS 조회일 FROM dual
)
-- 별칭은 feature/backend의 spot/detail.html 모델 필드에 맞춘다.
SELECT w.스팟명 AS "spotName",
       TO_CHAR(w.관측_일시, 'YYYY-MM-DD') AS "obsDate",
       TO_CHAR(w.관측_일시, 'HH24:MI:SS') AS "obsTime",
       w.파고_m AS "waveHeight", w.파주기_초 AS "wavePeriod",
       w.풍속_mps AS "windSpeed", w.풍향 AS "windDir", w.수온_c AS "waterTemp"
FROM 파도_관측 w CROSS JOIN 조회조건 q
WHERE w.관측_일시 >= q.조회일 AND w.관측_일시 < q.조회일 + 1
ORDER BY w.스팟명, w.관측_일시;

-- 프로시저 실행 후 날짜별 집계·판정 결과와 적용 기준을 조회한다.
WITH 조회조건 AS (
    SELECT DATE '2026-11-05' AS 시작일, DATE '2026-11-06' AS 종료일 FROM dual
)
SELECT a.스팟명,a.관측일,a.관측_건수,a.평균_파고_m,a.최대_파고_m,
       a.평균_파주기_초,a.안전_상태,a.주의_기준_m,a.위험_기준_m
FROM 파도_안전_판정 a CROSS JOIN 조회조건 q
WHERE a.관측일>=q.시작일 AND a.관측일<q.종료일+1
ORDER BY a.관측일,a.스팟명;

-- 현재 날짜 위험 알림과 이력. 반납 여부도 함께 보여준다.
SELECT n.알림번호,a.스팟명,a.관측일,r.일반회원_아이디,r.대여번호,
       e.장비명,r.반납_일시,n.발생_일시,h.처리_내용
FROM 파도_안전_알림 n
JOIN 파도_안전_판정 a ON a.판정번호=n.판정번호
JOIN 대여_내역 r ON r.대여번호=n.대여번호
JOIN 장비 e ON e.장비번호=r.장비번호
JOIN 파도_알림_이력 h ON h.알림번호=n.알림번호
WHERE a.관측일=TRUNC(SYSDATE)
ORDER BY n.알림번호;

-- 전체 기간 장비별 실적. 대여 이력이 없는 장비도 표시한다.
SELECT e.샵이름, e.장비번호, e.장비명,
       COUNT(r.대여번호) AS 전체_대여_건수,
       COUNT(r.반납_일시) AS 반납_완료_건수,
       COUNT(r.대여번호) - COUNT(r.반납_일시) AS 대여중_건수,
       NVL(SUM(r.최종_요금), 0) AS 확정_대여_매출
FROM 장비 e LEFT JOIN 대여_내역 r ON r.장비번호 = e.장비번호
GROUP BY e.샵이름, e.장비번호, e.장비명
ORDER BY e.샵이름, 전체_대여_건수 DESC, e.장비번호;
