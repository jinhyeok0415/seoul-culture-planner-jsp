# 서울결 (Seoul Culture Planner) — JSP 버전

서울시 문화행사를 검색하고, 가고 싶은 행사를 **내 일정**에 담아 관리하는 웹 서비스입니다.
서울 열린데이터광장 `culturalEventInfo` Open API에서 데이터를 **수집 → JSON 파싱 → DTO 변환 → MySQL 저장**한 뒤,
사용자 요청이 오면 **DB에서 검색·정렬·필터링·페이지네이션**하여 JSP로 보여 줍니다.

> 같은 주제의 React(Supabase) 버전: `seoul-culture-planner-react`

## 주요 기능

| 기능 | 설명 |
| --- | --- |
| 회원가입 / 로그인 / 로그아웃 | `HttpSession` 기반, 비밀번호는 BCrypt 해시로 저장, 로그인 시 세션 고정 공격 방지(세션 재발급) |
| 행사 검색·필터·정렬 | 제목·장소 키워드, 분류, 자치구, 무료 여부, 기간(진행중/예정/종료), 정렬 4종, 페이지네이션 (모두 DB 쿼리) |
| 행사 상세 | 포스터, 기간, 장소, 요금, 지도 좌표, 출연자·프로그램·설명 |
| 내 일정 CRUD | 행사를 일정에 담기(방문일·메모) / 수정 / 다녀옴 표시 / 삭제 — 로그인 사용자 전용, 본인 데이터만 접근 |
| 찜(관심 행사) | 행사 상세에서 ♡ 찜하기 / ♥ 해제, 내 찜 목록 (로그인 사용자 전용) |
| 관람 후기 | 별점(1~5) + 한줄평(300자) 작성·수정·삭제, 내 후기 목록 (행사당 1건, 본인만 조회) |
| 데이터 수집 | 서버 시작 시(행사가 비어 있을 때) 또는 "최신 행사 데이터 가져오기" 버튼(로그인 필요, 6시간 제한) |

## 기술 스택

- Java 17 (JDK 17 이상), **Maven**, Jakarta Servlet 6.1 / **JSP 4.0 / JSTL 3.0** (Tomcat 11)
- **MySQL 8** (`utf8mb4`), **JDBC + DAO 패턴**, 모든 SQL은 `PreparedStatement`
- **Gson** (JSON 파싱·DTO 변환), **BCrypt** (`at.favre.lib:bcrypt`)
- **MVC**: Model(`model`, `dto`, `dao`, `service`) / View(`WEB-INF/views/*.jsp`, JSTL+EL) / Controller(`controller/*Servlet`)
- **REST API**: `/api/plans`·`/api/favorites`·`/api/reviews` (GET/POST/PUT/DELETE), `/api/events`, `/api/sync`
- **Filter**: 인코딩(UTF-8) → 동일 출처 검사(CSRF 완화) → 로그인 검사
- **Bootstrap 5.3** + 커스텀 CSS, JUnit 6 (자동화 테스트 73개)

## 폴더 구조

```
JSP_Project
├─ pom.xml
├─ sql\
│   ├─ seoulgyeol.sql        ← 빈 MySQL에서 이것 하나만 실행하면 됩니다 (스키마 + 샘플 행사 + 테스트 계정)
│   ├─ schema.sql            ← 테이블 정의만
│   └─ sample_data.sql       ← 샘플 데이터만
└─ src
    ├─ main
    │   ├─ java\com\seoulgyeol\{config,controller,dao,dto,filter,listener,model,service,util,web}
    │   ├─ resources\db.properties.example
    │   └─ webapp\{WEB-INF\views,static\css,static\js}
    └─ test\java\com\seoulgyeol   ← JUnit
```

## 실행 방법 (로컬)

### 1. MySQL 준비

1. MySQL 8 서버를 실행합니다.
2. 아래 명령(또는 MySQL Workbench의 *Run SQL Script*)으로 `sql\seoulgyeol.sql` 을 실행합니다. DB `seoulgyeol` 이 자동으로 만들어집니다.
   ```
   mysql -u root -p --default-character-set=utf8mb4 < sql\seoulgyeol.sql
   ```
3. (권장) 앱 전용 계정을 만듭니다. 이미 쓰는 계정이 있으면 건너뛰어도 됩니다.
   ```sql
   CREATE USER 'seoulgyeol'@'localhost' IDENTIFIED BY '원하는_비밀번호';
   GRANT ALL PRIVILEGES ON seoulgyeol.*      TO 'seoulgyeol'@'localhost';
   GRANT ALL PRIVILEGES ON seoulgyeol_test.* TO 'seoulgyeol'@'localhost';  -- JUnit 용(선택)
   ```

### 2. 설정 파일 작성

`src\main\resources\db.properties.example` 을 같은 폴더에 `db.properties` 로 복사하고 값을 채웁니다.
(`db.properties` 는 `.gitignore` 에 있어 Git에 올라가지 않습니다.)

| 키 | 설명 |
| --- | --- |
| `db.url` | JDBC URL. `useUnicode=true&characterEncoding=UTF-8` 가 들어 있어야 한글이 깨지지 않습니다 |
| `db.user`, `db.password` | MySQL 계정 |
| `seoul.api.key` | [서울 열린데이터광장](https://data.seoul.go.kr) 일반 인증키(무료). **비워 두면** 수집만 꺼지고, SQL의 샘플 데이터로 화면은 그대로 동작합니다 |

### 3-A. Eclipse에서 실행

1. **File > Import > Maven > Existing Maven Projects** → 이 폴더(`JSP_Project`)를 선택 → Finish
2. **Window > Preferences > Server > Runtime Environments > Add > Apache Tomcat v11.0** 로 Tomcat 11 을 등록합니다.
3. 프로젝트 우클릭 → **Run As > Run on Server** → Tomcat 11 선택 → Finish
4. 브라우저에서 <http://localhost:8080/seoulgyeol/> 로 접속합니다. (Eclipse에서 컨텍스트 경로가 다르게 잡히면 Servers 뷰의 *Modules* 에서 Path 를 `/seoulgyeol` 로 맞추세요.)

> Tomcat 9 이하는 `javax.servlet` 을 쓰므로 이 프로젝트(`jakarta.servlet`)와 맞지 않습니다. 반드시 **Tomcat 10 이상(권장 11)** 을 쓰세요.

### 3-B. 명령줄에서 실행

```
mvn clean package
copy target\seoulgyeol.war C:\apache-tomcat-11.0.25\webapps\
C:\apache-tomcat-11.0.25\bin\startup.bat
```

### 4. 테스트 계정

| 이메일 | 비밀번호 |
| --- | --- |
| demo1@example.com | Test1234! |
| demo2@example.com | Test1234! |

직접 회원가입해도 됩니다. (비밀번호: 8자 이상, 영문+숫자)

## 자동화 테스트

```
mvn test
```

- JSON 파싱·DTO 변환, 비밀번호 해시, 입력 검증, 검색 조건 화이트리스트 — DB 없이 실행
- DAO·서비스(가입/로그인, 일정 CRUD, 소유자 격리, 한글 저장, 검색·정렬·필터·페이지네이션) — **테스트 전용 DB `seoulgyeol_test`** 에서 실행하며 매번 `sql/schema.sql` 로 초기화합니다. 실제 DB(`seoulgyeol`)는 건드리지 않고, 테스트 DB에 접속할 수 없으면 해당 테스트는 건너뜁니다.

## REST API

| 메서드 | 경로 | 설명 | 응답 |
| --- | --- | --- | --- |
| GET | `/api/events?q=&category=&district=&free=&period=&sort=&page=` | 행사 검색(공개) | 200 |
| GET | `/api/plans[?status=PLANNED\|DONE]` | 내 일정 목록 | 200 / 401 |
| POST | `/api/plans` `{eventId, visitDate, memo}` | 일정 추가 | 201 / 400 / 404 / 409 |
| PUT | `/api/plans/{id}` `{visitDate, memo, status}` | 일정 수정 | 200 / 400 / 404 |
| DELETE | `/api/plans/{id}` | 일정 삭제 | 200 / 404 |
| GET/POST | `/api/favorites` {eventId} | 내 찜 목록 / 찜 추가 | 200 / 201 / 404 / 409 |
| DELETE | `/api/favorites/{id}` | 찜 해제 | 200 / 404 |
| GET/POST | `/api/reviews` {eventId, rating, comment} | 내 후기 목록 / 작성 | 200 / 201 / 400 / 404 / 409 |
| GET/PUT/DELETE | `/api/reviews/{id}` | 후기 조회 / 수정 / 삭제 | 200 / 400 / 404 |
| POST | `/api/sync` | 서울 API에서 최신 행사 수집 | 200 / 401 / 502 |

## 보안·품질 포인트

- SQL 인젝션 방지: 모든 쿼리 `PreparedStatement`, 정렬(ORDER BY)은 화이트리스트, LIKE 와일드카드 이스케이프
- XSS 방지: JSP 출력은 `<c:out>` 으로 이스케이프, 스크립틀릿 미사용
- 인증·인가: `AuthFilter` 가 `/my/*`, `/api/plans*`, `/api/sync` 를 막고, DAO 쿼리는 항상 `user_id` 로 범위를 제한(다른 사용자 일정은 404)
- 비밀번호 BCrypt 해시, 로그인 실패 메시지 통일(계정 존재 여부 비노출), 세션 고정 방지, 오픈 리다이렉트 방지
- 한글: `EncodingFilter`(UTF-8), 모든 JSP `pageEncoding="UTF-8"`, DB·테이블 `utf8mb4`, JDBC URL 인코딩 옵션
- 설정 분리: `db.properties`(비밀번호·API 키)는 Git 제외, `db.properties.example` 만 저장소에 포함

## 알려진 한계

- 서울 API 원천 데이터에 일부 오입력(예: 종료일 2626년)이 있으며 그대로 저장합니다.
- 수집은 종료 후 60일 이내 행사만 저장합니다(`collect.keep.days`).

## 스크린샷

모든 화면은 실제 MySQL 데이터로 Playwright 가 촬영한 것입니다(`screenshots/ui`, 코드·다이어그램·테스트 결과는 `screenshots/code|diagrams|tests`).

| 홈 | 한글 검색 | 내 일정 |
| --- | --- | --- |
| ![홈](screenshots/ui/F0_01_home.png) | ![검색](screenshots/ui/F2_03_search_korean.png) | ![내 일정](screenshots/ui/F3_17_plans_list.png) |

| 로그인 실패 | 비로그인 접근 차단 | 모바일 390px |
| --- | --- | --- |
| ![로그인 실패](screenshots/ui/F1_09_login_fail.png) | ![차단](screenshots/ui/F1_07_protected_redirect.png) | ![모바일](screenshots/ui/R_23_responsive_mobile_390.png) |

테스트 결과: JUnit 73개 통과 → ![JUnit](screenshots/tests/junit_run.png)
