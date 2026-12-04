# 🏄 서핑 스팟 및 장비 대여 관리 시스템 (DB_Projects) 실행 가이드

본 문서는 **Spring Boot**와 **Oracle Database 21c Express Edition(XE)** 연동 환경에서 프로젝트를 로컬로 구동하고 테스트하는 방법 가이드 문서입니다.

---

## 1. 사전 준비 사항 (Prerequisites)
* **Java Development Kit (JDK):** Java 17 이상
* **Database:** Oracle Database 21c Express Edition (XE) 및 SQL Developer (또는 SQL*Plus)
* **IDE:** IntelliJ IDEA (권장) 또는 터미널 환경

---

## 2. 프로젝트 내려받기
GitHub 저장소에서 프로젝트를 클론하거나 ZIP 파일로 다운로드하여 압축을 해제합니다.

```bash
git clone https://github.com/hyeonjun28/DB_Projects.git
```

---

## 3. IntelliJ 프로젝트 설정
1. **IntelliJ IDEA**를 실행하고 `Open`을 눌러 프로젝트 폴더(`DB_Projects`)를 엽니다.
2. `File` → `Project Structure` → `Project`에서 **SDK**가 **Java 17**로 설정되어 있는지 확인합니다.
3. 우측 **Maven** 탭에서 의존성(Dependencies) 다운로드가 완료될 때까지 대기합니다.

---

## 4. Oracle DB 계정 생성 및 스키마 구축
본 프로젝트는 Oracle DB의 `XEPDB1` 플러그인 데이터베이스와 `SURF_APP` 계정을 사용합니다. (`src/main/resources/application.properties` 기준)

### ① `SURF_APP` 사용자 생성 및 권한 부여
SQL*Plus 또는 관리자 계정(`system`)으로 접속하여 아래 SQL을 실행합니다. (`비밀번호` 부분에 사용할 DB 비밀번호를 입력합니다.)

```sql
ALTER SESSION SET CONTAINER = XEPDB1;

CREATE USER SURF_APP IDENTIFIED BY 비밀번호;
GRANT CONNECT, RESOURCE, CREATE VIEW, CREATE TRIGGER, CREATE PROCEDURE TO SURF_APP;
ALTER USER SURF_APP QUOTA UNLIMITED ON USERS;
```

### ② 테이블 및 초기 데이터 생성
1. Oracle SQL Developer에서 아래 정보로 새 접속을 추가합니다.
   * **사용자 이름:** `SURF_APP`
   * **비밀번호:** 위에서 설정한 비밀번호
   * **호스트 이름:** `localhost` / **포트:** `1521`
   * **접속 유형:** **서비스 이름** 선택 후 `XEPDB1` 입력
2. 프로젝트 내 `database/` 폴더에 포함된 `.sql` 스크립트 파일들을 번호 순서대로 열어 **스크립트 실행(`F5`)** 후 **커밋(`F11`)**을 진행합니다.

---

## 5. 환경변수 설정 및 서버 실행
보안을 위해 DB 비밀번호는 코드에 직접 작성하지 않고 `DB_PASSWORD` 환경변수로 주입합니다. 프로젝트 루트 경로의 터미널에서 아래 명령어를 실행하세요.

### Windows PowerShell (IntelliJ 기본 터미널)
```powershell
$env:DB_PASSWORD="설정한_DB_비밀번호"
.\mvnw.cmd spring-boot:run
```

### Windows CMD (명령 프롬프트)
```cmd
set DB_PASSWORD=설정한_DB_비밀번호
mvnw.cmd spring-boot:run
```

> **정상 실행 확인:** 콘솔 로그에 `Tomcat started on port 8080` 메시지가 출력되면 서버가 정상적으로 구동된 것입니다.

---

## 6. 주요 기능 및 접속 URL
서버 실행 후 웹 브라우저에서 아래 주소로 접속하여 기능을 확인할 수 있습니다.

| 기능 구분 | 접속 URL | 설명 |
| :--- | :--- | :--- |
| **서핑 스팟 복합 검색** | `http://localhost:8080/spots` | 지형·수심·파고 조건별 스팟 검색 및 파도 상세 조회 |
| **장비 목록 조회** | `http://localhost:8080/equipments` | 보유 서핑 장비 목록 및 상태 확인 |
| **대여 등록 및 가능 여부 확인** | `http://localhost:8080/rentals/new` | 실시간 대여 가능 여부 조회 및 신규 대여 등록 |
| **대여 내역 조회** | `http://localhost:8080/rentals` | 전체 장비 대여 이력 조회 |
| **장비 반납 처리** | `http://localhost:8080/rentals/return` | 대여 중인 장비 반납 처리 |
| **대여 통계 조회** | `http://localhost:8080/rentals/stats` | 기간·장비별 대여 실적 및 통계 확인 |

---

## 7. 서버 종료 방법
* **터미널 실행 시:** 터미널 창에서 `Ctrl + C`를 입력한 뒤 `Y`를 눌러 종료합니다.
* **IntelliJ 실행 시:** 상단 또는 하단 실행 탭의 중지(`■`) 버튼을 클릭합니다.