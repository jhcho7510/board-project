# React + Spring Boot 게시판 (학습용)

목록 · 상세 · 등록 · 수정 · 삭제 · 페이징 · 검색 · **카테고리(여행·취미·일상)** · **로그인/회원가입** · **여행 글 지도 연동** 기능을 갖춘 게시판입니다.

| 구분 | 기술 |
|---|---|
| 프론트엔드 | React 18, React Router 6, Vite, fetch |
| 백엔드 | Spring Boot 3.3, Spring Data JPA **또는 MyBatis** (프로필로 선택), Validation, Spring Security (세션 로그인) |
| DB | H2 (파일 DB, 프로필별 설정) |
| 요구사항 | JDK 17 이상, Node.js 18 이상 |

## 실행 방법

### 1) 백엔드 (포트 8080)
```bash
cd backend
./gradlew bootRun          # 프로필 미지정 → local. 또는 IntelliJ에서 BoardApplication 실행
```

- (local) 시작 시 카테고리 3개(여행·취미·일상), 샘플 회원 4명, 글 55개가 자동 등록됩니다 (`DataInitializer`).
  테스트 계정: `user1` ~ `user4` / 비밀번호 `bd-sample-7Kq2x9`
  관리자 계정: `admin` / `bd-admin-4Rt8w2` (DB에 데이터가 이미 있어도 관리자 계정이 없으면 시작 시 생성)
- (local) H2 콘솔: http://localhost:8080/h2-console
  JDBC URL `jdbc:h2:file:./data/boarddb`, 사용자 `sa`, 비밀번호 없음

#### 프로필 (application-{local,dev,prod}.yml)
공통 설정은 `application.yml`, 환경별 차이는 프로필 파일에 있습니다. 프로필을 안 정하면 **local** 입니다.

| 항목 | local (내 PC) | dev (개발 서버) | prod (운영) |
|---|---|---|---|
| DB | H2 파일 `./data/boarddb` | `DB_URL` (기본 H2 `./data/boarddb-dev`) | `DB_URL`·`DB_USERNAME`·`DB_PASSWORD` **필수** |
| 테이블 자동 변경 (`ddl-auto`) | update | update | validate (첫 배포만 `JPA_DDL_AUTO=update`) |
| H2 콘솔 / SQL 로그 | 켬 / 켬 | 끔 / 끔 | 끔 / 끔 |
| 샘플 회원·글 | 생성 | 생성 | 없음 |
| 관리자(admin) 비밀번호 | `bd-admin-4Rt8w2` | `ADMIN_PASSWORD` (없으면 생성 안 함) | `ADMIN_PASSWORD` (없으면 생성 안 함) |
| CORS 허용 주소 | localhost:5173/5174 | `CORS_ALLOWED_ORIGINS` (기본 localhost) | `CORS_ALLOWED_ORIGINS` **필수** |
| 세션 쿠키 | HTTP 허용 | HTTP 허용 | HTTPS 전용 (`secure`) |

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'           # dev 로 실행
SPRING_PROFILES_ACTIVE=prod DB_URL=jdbc:h2:file:/srv/board/boarddb DB_USERNAME=sa DB_PASSWORD=비밀번호 \
  CORS_ALLOWED_ORIGINS=https://board.example.com ADMIN_PASSWORD=관리자비번 java -jar build/libs/board-backend-0.0.1-SNAPSHOT.jar
```
> - prod 에서 필수 환경변수를 빼먹으면 서버가 시작되지 않습니다 (예: `URL must start with 'jdbc'`).
> - MySQL·PostgreSQL 로 운영하려면 `build.gradle` 에 JDBC 드라이버(`runtimeOnly 'com.mysql:mysql-connector-j'` 등)를 추가하고 `DB_URL` 만 바꾸면 됩니다.
> - IntelliJ: Run Configuration > Active profiles 에 `dev` 입력.

#### JPA / MyBatis 선택 (mybatis 프로필)
DB 처리는 기본이 **JPA** 이고, `mybatis` 프로필을 **환경 프로필과 함께** 켜면 같은 API 가 **MyBatis** 로 동작합니다.
```bash
./gradlew bootRun --args='--spring.profiles.active=local,mybatis'    # local + MyBatis
SPRING_PROFILES_ACTIVE=prod,mybatis java -jar build/libs/board-backend-0.0.1-SNAPSHOT.jar
```
> `mybatis` 만 단독으로 켜면 local 설정(DB 파일·샘플 데이터)이 빠지므로 꼭 `local,mybatis` 처럼 함께 쓰세요.
> 시작 로그의 `데이터 접근 방식: JPA` / `MyBatis` 로 어느 쪽인지 확인할 수 있습니다.

| | JPA (기본) | MyBatis (`mybatis` 프로필) |
|---|---|---|
| 서비스 구현 | `service/jpa/Jpa*Service` | `mybatis/service/MyBatis*Service` |
| 테이블 ↔ 객체 | `entity/` (어노테이션 매핑) | `mybatis/domain/*VO` + SQL |
| SQL | 자동 생성 + JPQL(`PostRepository.search`) | 직접 작성: `resources/mapper/*.xml`, `MemberMapper`(어노테이션) |
| 테이블 생성 | Hibernate `ddl-auto` | `resources/db/mybatis/schema.sql` |
| 수정 | 엔티티 값 변경 → 변경 감지로 자동 UPDATE | `UPDATE` 문 직접 호출 |
| 장소(1:N) | `cascade`, `orphanRemoval` | 장소 DELETE 후 다중 행 INSERT (`<foreach>`) |
| 검색 조건 | `(:값 IS NULL OR ...)` 한 문장 | 동적 SQL `<where>`, `<if>`, `<choose>` |
| 초기 데이터 | `DataInitializer` | `MyBatisDataInitializer` (값은 `SampleData` 공유) |

- 컨트롤러는 `PostService`·`CategoryService`·`MemberService` **인터페이스**만 알고, 프로필(`@Profile`)에 따라 구현이 바뀝니다.
- 두 방식의 테이블 구조가 같아서 **같은 DB 파일을 번갈아 써도** 됩니다. (MyBatis 로 쓴 글을 JPA 로 읽기·삭제 확인)
- 테스트: `MyBatis*Test` 가 기존 테스트를 상속해 같은 시나리오를 MyBatis 로 한 번 더 실행합니다.

### 2) 프론트엔드 (포트 5173)
```bash
cd frontend
npm install
npm run dev
```
브라우저에서 http://localhost:5173 접속

## 폴더 구조
```
backend/src/main/java/com/example/board
├─ BoardApplication.java        # 시작 클래스
├─ entity/                      # [JPA] Post(게시글), Member(회원, role), Category(카테고리), Role(USER/ADMIN), PostPlace(여행 장소)
├─ repository/                  # [JPA] PostRepository(검색 쿼리), MemberRepository, CategoryRepository
├─ dto/                         # Post*/Page 응답, SignupRequest, LoginRequest, MemberResponse
├─ service/                     # PostService·CategoryService·MemberService 인터페이스 (컨트롤러가 사용)
│  └─ jpa/                      # [JPA] Jpa*Service — 기본 구현
├─ mybatis/                     # [MyBatis] mybatis 프로필에서 사용
│  ├─ domain/                   #   PostVO, PlaceVO, CategoryVO, MemberVO (테이블 한 행)
│  ├─ mapper/                   #   PostMapper, CategoryMapper (SQL 은 resources/mapper/*.xml), MemberMapper (@Select)
│  └─ service/                  #   MyBatis*Service
├─ controller/                  # PostController, AuthController, CategoryController, AdminCategoryController(관리자)
├─ security/                    # LoginMember(세션에 담기는 사용자), MemberDetailsService
├─ config/                      # SecurityConfig, CORS, JpaConfig(Auditing), 샘플 데이터(JPA/MyBatis 버전)
└─ exception/                   # 400 / 401 / 403 / 404 / 409 예외 처리

frontend/src
├─ api/                         # http.js(공통 fetch), postApi.js, authApi.js, geocodeApi.js(장소 검색)
├─ lib/naverMap.js              # 네이버 지도 JS API 로더 + 주소 변환
├─ lib/leaflet.js               # OpenStreetMap(Leaflet) CDN 로더 (네이버 키가 없을 때)
├─ lib/maps/                    # 지도 어댑터: naverAdapter, leafletAdapter (같은 사용법으로 감쌈)
├─ context/AuthContext.jsx      # 로그인 상태 전역 공유 (useAuth)
├─ components/                  # SearchBar, Pagination, CategoryMenu(상단 메뉴), RequireAuth(로그인 필수 가드), TravelMap(지도)
├─ hooks/useCategories.js       # 카테고리 목록 불러오기 (/api/categories, 한 번만 요청)
├─ pages/                       # PostList, PostDetail, PostForm, TravelPostForm(여행 지도 글쓰기), Login, Signup, CategoryAdmin(관리자)
└─ App.jsx                      # 라우팅 + 헤더 로그인 메뉴
```

## REST API
| 메서드 | URL | 설명 |
|---|---|---|
| GET | `/api/posts?page=0&size=10&category=여행&searchType=title&keyword=JPA` | 목록 (카테고리/페이징/검색) |
| GET | `/api/posts/{id}` | 상세 (조회수 +1) |
| GET | `/api/categories` | 카테고리 목록 (메뉴 순서, `mapEnabled` 포함) |
| GET | `/api/places/search?query=경복궁` | 장소 검색 — 네이버 지역 검색 API 대행 (로그인, 키 없으면 503) |
| GET | `/api/admin/categories` | 🔒관리자: 목록 (순서·글 수 포함) |
| POST | `/api/admin/categories` | 🔒관리자: 추가 `{ name, sortOrder?, mapEnabled? }` |
| PUT | `/api/admin/categories/{id}` | 🔒관리자: 이름·순서·지도 사용 수정 |
| DELETE | `/api/admin/categories/{id}` | 🔒관리자: 삭제 (글이 있으면 409) |
| PUT | `/api/admin/categories/order` | 🔒관리자: 순서 일괄 변경 `{ ids: [...] }` |
| POST | `/api/posts` | 등록 |
| PUT | `/api/posts/{id}` | 수정 (제목·내용) — 작성자 본인 또는 관리자 |
| DELETE | `/api/posts/{id}` | 삭제 — 작성자 본인 또는 관리자 |
| POST | `/api/auth/signup` | 회원가입 `{ username, password, nickname }` |
| POST | `/api/auth/login` | 로그인 `{ username, password }` → 세션 쿠키 발급 |
| POST | `/api/auth/logout` | 로그아웃 |
| GET | `/api/auth/me` | 현재 로그인 사용자 (비로그인 시 204) |

`category`: 카테고리 이름 (생략하면 전체, DB에 없는 이름이면 0건)  
`searchType`: `all`(제목+내용+작성자) · `title` · `content` · `writer`

등록/수정 요청 본문 예 (작성자는 서버가 로그인 정보로 자동 지정):
```json
{ "title": "제목", "content": "내용", "category": "일상" }
```

### 권한
| 기능 | 비로그인 | 로그인 | 작성자 본인 | 관리자 |
|---|---|---|---|---|
| 목록·상세 조회 | ✅ | ✅ | ✅ | ✅ |
| 글쓰기 | ❌ 401 | ✅ | ✅ | ✅ |
| 수정·삭제 | ❌ 401 | ❌ 403 | ✅ | ✅ (모든 글의 owner) |
| 카테고리 관리 | ❌ 401 | ❌ 403 | ❌ 403 | ✅ |

### 여행 글 (지도 연동)
지도 사용(`mapEnabled`)이 켜진 카테고리(기본: **여행**)는 글쓰기가 **지도 글쓰기**(`/travel/new`, 수정은 `/travel/{id}/edit`)로 바뀝니다.
- 장소 검색 또는 지도 클릭으로 장소 추가 → 이름·주소 자동 입력, 마커 드래그로 위치 조정
- ↑ ↓ 로 방문 순서 변경 → 지도에 번호 마커 + 이동 경로(점선) 표시, 최대 20곳
- 상세 화면에 지도와 장소 목록, 목록 화면 제목 옆에 📍장소 수 표시
- 지도는 **네이버 지도**. 키가 없거나 인증에 실패하면 OpenStreetMap(Leaflet) 으로 자동 전환되어 키 없이도 동작합니다.

#### 네이버 키 설정
| 용도 | 발급처 | 넣는 곳 |
|---|---|---|
| 지도 표시 + 지도 클릭 위치의 주소 | [네이버 클라우드 플랫폼](https://www.ncloud.com) > Maps > Application 등록 (Dynamic Map, **Reverse Geocoding** 선택) | `frontend/.env.local` 의 `VITE_NAVER_MAP_KEY_ID` (`.env.example` 참고) |
| 장소 이름 검색 (예: 경복궁) | [네이버 개발자센터](https://developers.naver.com) > 애플리케이션 등록 (검색 API) | 백엔드 환경변수 `NAVER_SEARCH_CLIENT_ID`, `NAVER_SEARCH_CLIENT_SECRET` |

- 지도 Application 의 **Web 서비스 URL** 에 `http://localhost:5173`, `http://localhost:5174` 를 등록해야 합니다. (안 하면 인증 실패 → OpenStreetMap 표시)
- 검색 API 의 Client Secret 은 브라우저에 노출되면 안 되므로 백엔드(`PlaceSearchService`)가 대신 호출합니다. 키가 없으면 OpenStreetMap 검색을 씁니다.
- `.env.local` 을 바꾸면 프론트 dev 서버를, 환경변수를 바꾸면 백엔드를 다시 시작하세요.
```bash
# 백엔드 실행 예 (macOS/Linux)
NAVER_SEARCH_CLIENT_ID=발급ID NAVER_SEARCH_CLIENT_SECRET=발급Secret ./gradlew bootRun   # IntelliJ 는 Run Configuration > Environment variables
```

장소는 `post_place` 테이블(글 1 : 장소 N)에 저장됩니다. 등록/수정 요청에 `places` 를 함께 보냅니다:
```json
{ "title": "서울 궁궐 코스", "content": "...", "category": "여행",
  "places": [ { "name": "경복궁", "address": "서울 종로구 사직로 161", "latitude": 37.5797, "longitude": 126.9767 } ] }
```
- `places` 생략(null) → 기존 장소 유지, `[]` → 모두 삭제, 배열 순서 = 방문 순서
- 지도 사용이 꺼진 카테고리로 글을 옮기면 장소가 삭제됩니다. 관리자가 지도 사용을 꺼도 저장된 장소는 지워지지 않습니다.

### 카테고리 관리
카테고리는 DB의 `category` 테이블(`id`, `name`, `sort_order`, `map_enabled`)에서 관리합니다.
관리자로 로그인하면 상단의 **[카테고리 관리]** 버튼(`/admin/categories`)에서 추가·이름 변경·순서 변경·삭제·**지도 사용 on/off**를 할 수 있고,
변경 즉시 상단 메뉴·검색창·글쓰기 선택지에 반영됩니다. H2 콘솔에서 직접 바꿀 수도 있습니다(새로고침 필요).
```sql
-- H2 콘솔(http://localhost:8080/h2-console)에서 실행
INSERT INTO category (name, sort_order) VALUES ('맛집', 4);
UPDATE category SET sort_order = 0 WHERE name = '일상';   -- 메뉴 맨 앞으로
```
> 글이 달린 카테고리는 삭제할 수 없습니다(FK). 먼저 글을 다른 카테고리로 옮기세요.

## 학습 포인트
1. **페이징**: `PageRequest.of(page, size, Sort)` → `Page<T>` → `PageResponse` DTO로 변환
2. **검색 + 카테고리**: `@Query` JPQL 하나에 `(:param IS NULL OR ...)` 조건을 써서 카테고리·검색어 조합을 한 메서드로 처리
3. **수정**: `save()` 없이 엔티티 값만 바꾸면 트랜잭션 종료 시 UPDATE (변경 감지)
4. **React 상태 유지**: 페이지·검색 조건을 URL 쿼리스트링(`useSearchParams`)에 저장 → 새로고침/뒤로가기에도 유지
5. **폼**: `name` 속성 하나의 `handleChange`로 여러 입력값 관리, 등록/수정 폼 재사용
6. **로그인**: Spring Security 세션 인증(`SecurityConfig`), BCrypt 비밀번호, `@AuthenticationPrincipal` 로 로그인 사용자 주입
7. **React 인증 상태**: Context(`AuthContext`)로 전역 공유, `RequireAuth` 로 로그인 필수 페이지 보호
8. **1:N 연관관계**: `Post` ↔ `PostPlace` (`cascade`, `orphanRemoval`, `@OrderBy`, `@BatchSize` 로 N+1 방지)
9. **외부 라이브러리 연동**: DOM 을 직접 다루는 지도 라이브러리를 `useRef` + `useEffect` 로 React 에 감싸기 (`TravelMap`), 어댑터로 네이버/OSM 교체
10. **API 키 보호**: 비밀키가 필요한 외부 API 는 백엔드가 대신 호출 (`/api/places/search`)
11. **JPA vs MyBatis**: 같은 기능을 두 방식으로 — 인터페이스 + `@Profile` 로 구현 교체, 동적 SQL, `resultMap` 의 `<collection>`, `useGeneratedKeys`, IN 쿼리로 N+1 방지

## 참고
- 테스트(`./gradlew test`)는 `src/test/resources/application-test.yml`의 메모리 DB를 사용하므로 실행용 DB 파일(`data/boarddb`)을 건드리지 않습니다.
- 개발 모드에서 `React.StrictMode` 때문에 상세 페이지 요청이 두 번 실행되어 **조회수가 2씩 오를 수 있습니다.**
  (`main.jsx`에서 StrictMode를 빼거나, 빌드된 운영 모드에서는 1씩 증가합니다.)
- local 은 파일 DB 라 서버를 재시작해도 데이터가 남습니다. 매번 초기화하려면 `application-local.yml` 의 URL을
  `jdbc:h2:mem:boarddb` 로 바꾸세요.
