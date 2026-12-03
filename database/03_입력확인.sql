SELECT '일반회원' AS 테이블명, COUNT(*) AS 행수 FROM 일반회원
UNION ALL
SELECT '비즈니스회원' AS 테이블명, COUNT(*) AS 행수 FROM 비즈니스회원
UNION ALL
SELECT '서핑스팟' AS 테이블명, COUNT(*) AS 행수 FROM 서핑스팟
UNION ALL
SELECT '서핑샵' AS 테이블명, COUNT(*) AS 행수 FROM 서핑샵
UNION ALL
SELECT '프로그램' AS 테이블명, COUNT(*) AS 행수 FROM 프로그램
UNION ALL
SELECT '회원_관리' AS 테이블명, COUNT(*) AS 행수 FROM 회원_관리
UNION ALL
SELECT '인접_위치' AS 테이블명, COUNT(*) AS 행수 FROM 인접_위치
UNION ALL
SELECT '리뷰및방문로그' AS 테이블명, COUNT(*) AS 행수 FROM 리뷰및방문로그
UNION ALL
SELECT '예약_이용' AS 테이블명, COUNT(*) AS 행수 FROM 예약_이용;
