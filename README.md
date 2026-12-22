# backend-samples

백엔드 샘플 프로젝트 5개를 한 저장소에 모았습니다. 각 폴더는 서로 의존하지 않고 따로 빌드합니다.

## 샘플 목록

| 폴더 | 내용 | 스택 | DB·인프라 |
|---|---|---|---|
| [`spring-petclinic/`](spring-petclinic/) | PetClinic 웹 애플리케이션 | Java 17, Spring Boot, Maven·Gradle | H2 내장(기본), MySQL·PostgreSQL 선택 |
| [`order-service/`](order-service/) | 주문 REST API (JPA, MyBatis, JWT, Kafka consumer, WebSocket) | Java 17, Spring Boot 3.5.3, Gradle | PostgreSQL |
| [`gateway-service/`](gateway-service/) | `/api/v1/orders/**`를 하위 서비스로 넘기는 API gateway | Java 17, Spring Cloud Gateway (WebFlux), Gradle | 없음 |
| [`error-envelope-service/`](error-envelope-service/) | 오류 응답 형식을 감싸는(error envelope) REST API | Java 17, Spring Boot 3.5.3, Gradle | PostgreSQL |
| [`legacy-tram/`](legacy-tram/) | HTTP와 비동기 메시지를 지나는 trace-id 전파 예제 (서비스 3개) | Java 8, Spring Boot 2.7.18, Eventuate Tram | MySQL, Kafka, ZooKeeper (Docker Compose) |

## 출처

| 폴더 | 원본 저장소 | 원본 경로 | 가져온 커밋 (`main`) |
|---|---|---|---|
| `spring-petclinic/` | [baekchangjoon/spring-petclinic](https://github.com/baekchangjoon/spring-petclinic) | 저장소 전체 | `b6f939355e8790202ddfc71e3f3507252745ed37` |
| `error-envelope-service/` | [baekchangjoon/graph-rag-test-generator](https://github.com/baekchangjoon/graph-rag-test-generator) | `samples/error-envelope-service` | `c6654bfa2951b51dc24fdf6f7f5da98e2dbcd2aa` |
| `gateway-service/` | 위와 같음 | `samples/gateway-service` | 위와 같음 |
| `legacy-tram/` | 위와 같음 | `samples/legacy-tram` | 위와 같음 |
| `order-service/` | 위와 같음 | `samples/order-service` | 위와 같음 |

- 원본의 커밋 이력을 보존했습니다. 경로를 바꾸면서 커밋 SHA는 새로 만들어졌으므로, 위 SHA는 원본 저장소에서 조회하세요.
- 커밋 메시지의 `#번호`는 원본 저장소의 이슈·PR 번호입니다.
- 원본의 태그는 가져오지 않았습니다.
- `order-service`, `gateway-service`, `error-envelope-service`에는 단독 빌드용 파일(`settings.gradle.kts`, `gradle/`, `gradlew`)을 추가했고, `build.gradle.kts`에 toolchain·test 설정을 덧붙였습니다.

## 빌드와 실행

준비물: JDK 17, Docker. 아래 명령은 저장소 루트에서 시작합니다.

### spring-petclinic

```bash
cd spring-petclinic
./mvnw verify            # 또는 ./gradlew build
./mvnw spring-boot:run   # http://localhost:8080
```

### order-service, error-envelope-service

테스트는 Testcontainers로 PostgreSQL을 띄웁니다. 실행할 때는 PostgreSQL을 직접 준비합니다.

```bash
docker run --rm -d --name sample-postgres -p 5432:5432 \
  -e POSTGRES_HOST_AUTH_METHOD=trust -e POSTGRES_DB=sample postgres:16-alpine

cd order-service         # 또는 error-envelope-service
./gradlew build
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/sample \
SPRING_DATASOURCE_USERNAME=postgres \
./gradlew bootRun        # http://localhost:8080/actuator/health

docker stop sample-postgres
```

`POSTGRES_HOST_AUTH_METHOD=trust`는 비밀번호 없이 접속을 허용하므로 로컬 확인에만 사용하세요.

### gateway-service

```bash
cd gateway-service
./gradlew build
ORDERS_URI=http://localhost:8081 ./gradlew bootRun   # http://localhost:8080/actuator/health
```

`ORDERS_URI`는 `/api/v1/orders/**` 요청을 넘겨받는 서비스의 주소입니다.

### legacy-tram

Docker Compose가 Java 8 빌드까지 처리합니다.

```bash
cd legacy-tram
docker compose -f docker-compose.yml -f docker-compose.e2e.yml \
  up -d --build --wait order-web reservation ledger eventuate-cdc-service
curl -s -X POST http://localhost:58080/orders -H 'Content-Type: application/json' -d '{"userId":"user-1","amount":100}'
docker compose -f docker-compose.yml -f docker-compose.e2e.yml down -v
```

[`legacy-tram/README.md`](legacy-tram/README.md)는 원본 그대로입니다. 그 안의 `samples/legacy-tram` 경로는 `legacy-tram`으로 읽고, `e2e/run-legacy-tram-sleuth-e2e.sh`는 원본 저장소에만 있습니다. 그 README의 `{"item":"widget-1"}` 요청 예시는 현재 코드와 맞지 않아 HTTP 500이 납니다. 위 예시를 사용하세요.

## CI

[`.github/workflows/petclinic-ci.yml`](.github/workflows/petclinic-ci.yml)이 `spring-petclinic/`을 Gradle과 Maven으로 빌드·테스트하고 Swagger UI 응답을 확인합니다. `spring-petclinic/` 또는 이 workflow 파일이 바뀐 `main` 대상 push와 PR에서만 실행됩니다. 나머지 샘플에는 CI가 없습니다.

GitHub Actions는 저장소 루트의 `.github/workflows/`만 실행하므로, 원본에서 가져온 `spring-petclinic/.github/workflows/`의 파일 3개는 동작하지 않습니다. 그중 `ci.yml`만 위 파일로 복사해 적용했고, `sonar.yml`과 `deploy-and-test-cluster.yml`은 적용하지 않았습니다.

## 주의

샘플에 있는 비밀번호와 JWT 서명 키는 로컬 실습용 값입니다. 실제 환경에 사용하지 마세요.

## 라이선스

`spring-petclinic/`은 [Apache License 2.0](spring-petclinic/LICENSE.txt)을 따릅니다. 나머지 4개 샘플은 원본 저장소에 라이선스 파일이 없습니다.
