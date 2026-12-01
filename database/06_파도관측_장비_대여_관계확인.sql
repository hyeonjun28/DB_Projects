-- 05 적용 후 조회. 기존 서핑스팟, 서핑샵, 일반회원과의 연결을 확인한다.

-- 스팟별 특정 날짜 파도 정보 (샘플 1건)
SELECT s.스팟명, w.관측_일시, w.파고_m, w.파주기_초, w.풍속_mps, w.풍향, w.수온_c
FROM 서핑스팟 s
JOIN 파도_관측 w ON w.스팟명 = s.스팟명
WHERE s.스팟명 = '기사문 해변_1'
  AND w.관측_일시 >= DATE '2026-11-05'
  AND w.관측_일시 < DATE '2026-11-06'
ORDER BY w.관측_일시;

-- 매장별 장비 (샘플 2건)
SELECT s.샵이름, e.장비번호, e.장비명, e.장비_종류, e.시간당_대여료, e.장비_상태
FROM 서핑샵 s
JOIN 장비 e ON e.샵이름 = s.샵이름
WHERE s.샵이름 = 'vero서프 1호점'
ORDER BY e.장비번호;

-- 회원별 대여 내역 (샘플 1건)
SELECT m.아이디, r.대여번호, e.장비명, r.대여_일시, r.반납_일시, r.최종_요금
FROM 일반회원 m
JOIN 대여_내역 r ON r.일반회원_아이디 = m.아이디
JOIN 장비 e ON e.장비번호 = r.장비번호
WHERE m.아이디 = 'user_1000'
ORDER BY r.대여_일시 DESC, r.대여번호 DESC;
