# Boarding Reservation API — ASM+Z3 분석 대상 엔드포인트 설계

작성일: 2026-06-14

## 목적

ASM(바이트코드 분석) + Z3(제약 해결) 조합으로 Spring Boot 컨트롤러·서비스를 분석해
**엔드포인트 파라미터 조합을 생성**하는 도구의 테스트 대상을 만든다. petclinic에 새 CRUD
API를 추가하되, 컨트롤러와 서비스 양쪽에:

- **Z3로 풀이 가능한 분기**(요청 파라미터에 대한 선형 정수/문자열 동등·길이 제약)와
- **풀이가 어려운 분기**(DB 상태 의존, 시간/난수/환경, 정규식·해싱·문자열 연산, 비선형/부동소수)

를 섞어 넣는다. 코드에는 분류 라벨을 달지 않는다(블라인드 대상). 본 문서의 분류표가
도구 평가용 정답지(ground truth) 역할을 한다.

엔드포인트는 실제로 호출 가능해야 하고, 모든 분기를 통과한 값은 DB에 쓰이고/읽히고/
수정되어야 한다.

## 범위

- 새 도메인: 펫 **보딩(숙박) 예약** `Reservation` — Owner/Pet/Vet과 무관한 완전 독립 엔티티.
- 단일 엔티티로 GET/POST/PUT/DELETE 전부 커버.
- 기존 도메인·테스트는 건드리지 않는다.

## 비목표 (YAGNI)

- 인증/인가 체계 변경 없음(기존 JWT `/api/**` 그대로 사용).
- 페이징/정렬/HATEOAS/감사로그 등 부가 기능 없음.
- 엔티티 여러 개로 분산하지 않음.

## 아키텍처 / 레이어

새 패키지 `org.springframework.samples.petclinic.boarding`:

| 구성요소 | 책임 |
| :-- | :-- |
| `Reservation extends BaseEntity` | JPA 엔티티, 테이블 `reservations` (Integer IDENTITY id) |
| `PriceTier` (enum) | `BASIC, PREMIUM, VIP` |
| `ReservationStatus` (enum) | `PENDING, CONFIRMED, CHECKED_IN, CANCELLED` |
| `ReservationRepository extends JpaRepository<Reservation,Integer>` | 표준 CRUD + DB 상태 의존 분기용 커스텀 쿼리 |
| `ReservationService` | **조건문의 대부분** + 도메인 예외 발생 |
| `ReservationRestController` (`@RestController`, `/api/reservations`) | 요청 수준 가드 조건문, 도메인 예외 → HTTP 상태 매핑 |
| 요청/응답 DTO (`record`) | `CreateReservationRequest`, `UpdateReservationRequest`, `ReservationResponse` |
| 도메인 예외 | `ReservationValidationException`(→400/422), `ReservationNotFoundException`(→404), `ReservationConflictException`(→409) |

조건문은 컨트롤러(요청 형식·기본 범위 가드)와 서비스(도메인 규칙·DB 상태·상태머신)
양쪽에 분산한다.

## 엔티티 필드

다양한 제약 형태를 만들기 위해 선정:

| 필드 | 타입 | 제약에 쓰이는 성격 |
| :-- | :-- | :-- |
| `id` | Integer | PK |
| `petName` | String | 문자열 길이 |
| `ownerEmail` | String | 정규식(어려움) |
| `promoCode` | String (nullable) | 동등 비교(쉬움) / 해싱(어려움) |
| `roomNumber` | int | 선형 범위 |
| `nights` | int | 선형 범위 |
| `animalCount` | int | 선형 비교 |
| `loyaltyPoints` | int | 선형 비교(조건부) |
| `priceTier` | PriceTier | 동등 비교 |
| `depositAmount` | double | 비선형/부동소수(어려움) |
| `checkInDate` | LocalDate | 시간(어려움) |
| `status` | ReservationStatus | 상태머신 |
| `createdAt` | LocalDateTime | 메타 |

## 엔드포인트 & 조건 분류 (정답지)

> 코드에는 아래 분류 주석/라벨을 넣지 않는다. 이 표만 정답지로 사용.

### POST /api/reservations (생성 — 가장 빽빽한 관문)
- **Z3 풀이 가능**
  - `nights ∈ [1,30]`
  - `roomNumber ∈ [100,499]`
  - `animalCount ∈ [1,4]`
  - `priceTier == VIP ⇒ loyaltyPoints ≥ 500`
  - `promoCode.equals("WELCOME10")` → 로열티 +100 (실제 서비스 분기) 및 응답 `promoApplied=true`
  - `petName.length() ∈ [2,50]`
- **어려움**
  - `ownerEmail.matches("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$")` — 정규식
  - `depositAmount * 1.1 >= nights * tierRate` — 비선형/부동소수
  - `repository.countByRoomNumberAndStatus(roomNumber, CONFIRMED) < ROOM_CAPACITY` — DB 상태
  - `checkInDate.isAfter(LocalDate.now())` — 시간
  - `promoCode != null && Math.floorMod(promoCode.hashCode(), 7) == 3` — 해싱(보너스 +50 분기; `floorMod`라 항상 0..6 → 도달 가능)
- 통과 시: `status=PENDING, createdAt=now`로 영속화 → 201 + `ReservationResponse`
- 실패 시: 400/422(검증), 409(정원 초과)

### GET /api/reservations/{id}
- **풀이 가능:** `id > 0` (아니면 400)
- 존재하지 않으면 404
- **어려움:** 쿼리파라미터 `?includeStale=false`일 때 `checkInDate < LocalDate.now()`(과거) 예약은 404 취급(시간)

### GET /api/reservations?minNights=&tier=&recentOnly=
- **풀이 가능:** `minNights` 적용(`nights >= minNights`), `tier` 동등 필터
- **어려움:** `recentOnly=true` → `createdAt`가 `LocalDateTime.now().minusDays(7)` 이후만(시간)
- 200 + 목록

### PUT /api/reservations/{id} (수정 + 상태머신)
- **풀이 가능**
  - 새 `nights ∈ [1,30]`
  - 상태 전이 적법성: `PENDING→CONFIRMED` 허용, `CHECKED_IN→PENDING` 불가, `CANCELLED`에서 전이 불가 등(enum 로직)
- **어려움**
  - `newNights != existing.nights`이면 변경된 기간에 대해 DB 정원 재확인 — DB 상태
  - 수정 허용은 `LocalDate.now().isBefore(existing.checkInDate)`일 때만 — 시간
- 통과 시 갱신 → 200 + 갱신된 `ReservationResponse`; 위반 시 409/422; 없으면 404

### DELETE /api/reservations/{id}?confirm=true
- **풀이 가능**
  - `confirm == true` 필수(아니면 400)
  - `status ∈ {PENDING, CANCELLED}`일 때만 삭제 가능(아니면 409)
- **어려움**
  - `checkInDate`가 `now` 기준 48시간 이내면 삭제 차단 — 시간
- 통과 시 삭제 → 204; 없으면 404

## 영속화

- `db/h2/schema.sql`에 `reservations` 테이블 추가(런타임+테스트 필수, `database=h2`가 기본).
- `db/mysql/schema.sql`, `db/postgres/schema.sql`에도 동일 컬럼으로 반영(패리티).
- 각 `data.sql`에 시드 ~5행(다양한 status/tier/checkInDate)으로 GET/PUT/DELETE 대상 제공.
- `spring.jpa.hibernate.ddl-auto=none` 유지 — DDL은 schema.sql이 담당.

## 보안

- 엔드포인트는 기존 JWT 보호 `/api/**` 하위. `SecurityConfig`는 이미 `/api/**`를
  `authenticated()`로 두므로 **변경 없음**.
- 호출자는 `POST /api/auth/login`(admin/password)으로 JWT를 받아 `Authorization: Bearer`로 호출.

## 테스트

두 종류 모두 추가한다.

### 1) 인프로세스 통합 테스트 (`@SpringBootTest`)
- `@SpringBootTest(webEnvironment=RANDOM_PORT)` + MockMvc 또는 TestRestTemplate.
- 각 테스트는 `/api/auth/login`으로 실제 JWT 획득(또는 `JwtUtil`로 발급) 후 호출.
- 커버리지:
  - 전체 정상 CRUD 왕복: 모든 분기를 통과하는 값으로 생성→조회→수정→삭제, H2에 실제 read/write/update 확인.
  - 대표적인 풀이가능/어려움 분기 각각에 대한 실패 케이스(400/409/422/404).

### 2) 아웃오브프로세스 REST Assured 블랙박스 테스트
- 기존 하니스 재사용: `src/test/java/.../api` 패키지, `@Tag("blackbox")`,
  `ApiBlackBoxTestSupport` 상속(베이스 URL·JWT 캐싱·병렬 설정 그대로).
- 새 클래스 `ReservationApiBlackBoxIT` — 실행 중인 서버(`build/libs`의 bootJar, JDK 17)에
  대해 순수 HTTP로 새 엔드포인트의 CRUD 정상 경로 + 대표 거부 케이스 검증.
- `./gradlew blackboxTest`로 기존 블랙박스 스위트와 함께 실행.

## 빌드/런타임 메모

- 빌드·실행 모두 JDK 17(현재 Maven/Gradle toolchain/CI 모두 17로 정렬됨).
- 블랙박스는 plain `spring-boot:run` 대신 bootJar 또는 devtools restart 비활성으로 서버 기동.

## 위험 & 완화

- **정규식/해싱/시간 분기로 인해 정상 경로 생성이 어려워질 수 있음** → 정상 CRUD 테스트는
  현재 시각 기준 미래 `checkInDate`, 유효 이메일, 길이 통과 `petName`, `promoCode="WELCOME10"`
  등 "확실히 통과하는" 값 세트를 사용해 결정적으로 통과시킨다.
- **부동소수 비교 비결정성** → `depositAmount` 분기는 여유 있는 값으로 통과시키고, 경계값은
  실패 케이스에서만 사용.
- **블랙박스의 stale-jar 함정** → 새 엔드포인트가 404면 `bootJar --rerun-tasks`로 재빌드.

## 산출물 요약

- `boarding` 패키지: 엔티티, enum 2개, 리포지토리, 서비스, 컨트롤러, DTO 3개, 예외 3개.
- 스키마/시드: h2/mysql/postgres `schema.sql`+`data.sql`.
- 테스트: `ReservationApiIntegrationTests`(@SpringBootTest), `ReservationApiBlackBoxIT`(REST Assured).
