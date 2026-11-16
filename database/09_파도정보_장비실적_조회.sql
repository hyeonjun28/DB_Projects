WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK

-- 날짜별 파도 정보. 보고 싶은 날짜로 바꾸어 실행한다.
WITH 조회조건 AS (
    SELECT DATE '2026-11-05' AS 조회일 FROM dual
)
SELECT w.스팟명, TRUNC(w.관측_일시) AS 관측일, w.관측_일시, w.파고_m, w.파주기_초
FROM 파도_관측 w CROSS JOIN 조회조건 q
WHERE w.관측_일시 >= q.조회일 AND w.관측_일시 < q.조회일 + 1
ORDER BY w.스팟명, w.관측_일시;

-- 전체 기간 장비별 실적. 대여 이력이 없는 장비도 표시한다.
SELECT e.샵이름, e.장비번호, e.장비명,
       COUNT(r.대여번호) AS 전체_대여_건수,
       COUNT(r.반납_일시) AS 반납_완료_건수,
       COUNT(r.대여번호) - COUNT(r.반납_일시) AS 대여중_건수,
       NVL(SUM(r.최종_요금), 0) AS 확정_대여_매출
FROM 장비 e LEFT JOIN 대여_내역 r ON r.장비번호 = e.장비번호
GROUP BY e.샵이름, e.장비번호, e.장비명
ORDER BY e.샵이름, 전체_대여_건수 DESC, e.장비번호;
