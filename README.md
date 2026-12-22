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

## 빌드와 실행

준비물: JDK 17, Docker. 아래 명령은 저장소 루트에서 시작합니다.

### spring-petclinic

```bash
cd spring-petclinic
./mvnw verify            # 또는 ./gradlew build
./mvnw spring-boot:run   # http://localhost:8080
```

### order-service, error-envelope-service

실행하려면 PostgreSQL이 필요합니다. 아래 예시는 Docker로 띄웁니다.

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
docker compose up -d --build --wait order-web reservation ledger eventuate-cdc-service
curl -s -X POST http://localhost:58080/orders -H 'Content-Type: application/json' -d '{"userId":"user-1","amount":100}'
docker compose down -v
```

[`legacy-tram/README.md`](legacy-tram/README.md)에 구성도와 추가 실행 방법이 있습니다.

## 주의

샘플에 있는 비밀번호와 JWT 서명 키는 로컬 실습용 값입니다. 실제 환경에 사용하지 마세요.

## 라이선스

`spring-petclinic/`은 Spring PetClinic을 수정한 것으로 [Apache License 2.0](spring-petclinic/LICENSE.txt)을 따릅니다. 나머지 4개 샘플에는 라이선스 파일이 없습니다.
