# Out-of-process black-box API tests

These tests exercise the PetClinic REST API (`/api/**`) as a true external client,
using [REST Assured](https://rest-assured.io/). They do **not** boot the Spring
application context — they talk to a **separately running** server over HTTP.

| Class                      | Endpoint(s) under test            |
|----------------------------|-----------------------------------|
| `AuthApiBlackBoxIT`        | `POST /api/auth/login`, `/validate` |
| `OwnerApiBlackBoxIT`       | `GET/POST/PUT /api/owners`        |
| `PetApiBlackBoxIT`         | `GET/POST /api/pets`, `/api/pets/types` |
| `VetApiBlackBoxIT`         | `GET /api/vets`                   |

`ConcurrencyBlackBoxIT` is a dedicated **concurrency probe**: it fires many
simultaneous writes (concurrent owner creation, concurrent pet creation on the same
owner) and asserts the invariants that must hold regardless of interleaving (distinct
ids, no lost updates, no 500s).

All tests are tagged `@Tag("blackbox")` and use the `*IT` suffix, so they are
**excluded from the normal unit-test run** (`mvn test` / `gradle test`).

## Parallel execution

The blackbox runners (the `blackbox` Maven profile and the Gradle `blackboxTest`
task) enable JUnit 5 parallel execution — **concurrent classes and methods**,
fixed parallelism 8 — specifically so that any server-side concurrency problems
surface. This is scoped to those runners only; the regular `test` run is unaffected.

The harness is built to be thread-safe (base URI fixed once at class init, shared
bearer token obtained once behind a lock, and a single bounded pooling HTTP client),
so a failure points at the server under test, not at the test code.

> **Run against a stable server, not `spring-boot:run` with DevTools.** This project
> includes `spring-boot-devtools`, whose auto-restart watches the classpath. A build
> or recompile during a test run triggers a restart, and the parallel burst then hits
> the brief window where Tomcat is down → `Connection refused`. For black-box testing
> either run the packaged jar (`java -jar target/spring-petclinic-*.jar`, which has no
> DevTools) or disable restart: `SPRING_DEVTOOLS_RESTART_ENABLED=false ./mvnw spring-boot:run`.

## Running

1. Start the application (in a separate shell):

   ```bash
   ./mvnw spring-boot:run        # or: ./gradlew bootRun
   ```

2. Run the black-box tests against it:

   ```bash
   # Maven (uses the `blackbox` profile)
   ./mvnw test -Pblackbox -Dpetclinic.base-url=http://localhost:8080

   # Gradle (dedicated task)
   ./gradlew blackboxTest -Dpetclinic.base-url=http://localhost:8080
   ```

The target URL defaults to `http://localhost:8080`. Override it with the
`petclinic.base-url` system property or the `PETCLINIC_BASE_URL` environment
variable to point at any deployed instance.

## Notes

- Authentication uses the hard-coded `admin`/`password` credentials from
  `CustomUserDetailsService`; `ApiBlackBoxTestSupport` logs in once and reuses the
  JWT as a bearer token.
- Assertions target the seeded H2 data (`db/h2/data.sql`), e.g. owner #1 is
  *George Franklin* with pet *Leo*.
- REST Assured 5.5.x requires Groovy 4.x; Spring Boot 4 manages Groovy 5, so both
  builds pin `groovy.version` back to `4.0.27`.
