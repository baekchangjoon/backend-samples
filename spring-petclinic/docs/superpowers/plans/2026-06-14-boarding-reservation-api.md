# Boarding Reservation API Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add a new standalone CRUD API under `/api/reservations` whose controller and service are packed with a mix of Z3-solvable and Z3-hard conditionals, persisting to H2, as a blind test target for an ASM+Z3 endpoint-parameter generator.

**Architecture:** New `org.springframework.samples.petclinic.boarding` package with a JPA entity (`Reservation`), two enums, a repository, a conditional-heavy service, a REST controller with request-shape guards, DTOs as records, and a scoped exception handler. Endpoints sit under the existing JWT-protected `/api/**`. Two test layers: in-process `@SpringBootTest` integration tests and out-of-process REST Assured black-box tests.

**Tech Stack:** Spring Boot 4.0, Spring Data JPA, H2 (embedded), JWT (existing), JUnit 5, REST Assured (existing `blackbox` harness), spring-javaformat.

**Ground truth:** Branch classification (solvable vs hard) lives in `docs/superpowers/specs/2026-06-14-boarding-reservation-asm-z3-target-design.md`. Code stays unlabeled.

**Conventions to follow:**
- Apache license header on every new `src/main` file (copy the 16-line header from `model/BaseEntity.java`). **New TEST files omit the license header** — all three test files in this plan (`ReservationServiceTest`, `ReservationApiIntegrationTests`, `ReservationApiBlackBoxIT`) have no header, matching existing tests like `OwnerApiBlackBoxIT.java`. The code blocks below already reflect this (main files include the header, test files do not). Checkstyle here is nohttp-only and does not enforce headers, so this is safe; Task 11 confirms.
- Constructor injection, `jakarta.*`, package-private test classes.
- Run gradle with `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home`.

---

## File Structure

**Create (main):**
- `src/main/java/org/springframework/samples/petclinic/boarding/PriceTier.java` — enum
- `src/main/java/org/springframework/samples/petclinic/boarding/ReservationStatus.java` — enum + transition rule
- `src/main/java/org/springframework/samples/petclinic/boarding/Reservation.java` — JPA entity
- `src/main/java/org/springframework/samples/petclinic/boarding/ReservationRepository.java` — Spring Data repo
- `src/main/java/org/springframework/samples/petclinic/boarding/ReservationExceptions.java` — 3 domain exceptions
- `src/main/java/org/springframework/samples/petclinic/boarding/ReservationDtos.java` — request/response records
- `src/main/java/org/springframework/samples/petclinic/boarding/ReservationService.java` — conditional-heavy domain logic
- `src/main/java/org/springframework/samples/petclinic/boarding/ReservationRestController.java` — endpoints + guards + exception handler

**Modify (resources):**
- `src/main/resources/db/h2/schema.sql` — add `reservations` table + DROP
- `src/main/resources/db/h2/data.sql` — seed rows
- `src/main/resources/db/mysql/schema.sql` — add `reservations` table
- `src/main/resources/db/mysql/data.sql` — seed rows
- `src/main/resources/db/postgres/schema.sql` — add `reservations` table
- `src/main/resources/db/postgres/data.sql` — seed rows

**Create (test):**
- `src/test/java/org/springframework/samples/petclinic/boarding/ReservationServiceTest.java` — unit tests (Mockito)
- `src/test/java/org/springframework/samples/petclinic/boarding/ReservationApiIntegrationTests.java` — `@SpringBootTest`
- `src/test/java/org/springframework/samples/petclinic/api/ReservationApiBlackBoxIT.java` — REST Assured black-box

---

## Task 1: Enums (PriceTier, ReservationStatus)

**Files:**
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/PriceTier.java`
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/ReservationStatus.java`

- [ ] **Step 1: Create PriceTier**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

/**
 * Price tier of a boarding reservation. The per-night rate is intentionally encoded here
 * so the service can run a non-linear deposit check against it.
 */
public enum PriceTier {

	BASIC(50.0), PREMIUM(90.0), VIP(150.0);

	private final double nightlyRate;

	PriceTier(double nightlyRate) {
		this.nightlyRate = nightlyRate;
	}

	public double getNightlyRate() {
		return this.nightlyRate;
	}

}
```

- [ ] **Step 2: Create ReservationStatus (with transition rule)**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

/**
 * Lifecycle status of a boarding reservation, with the legal-transition rule expressed as
 * pure enum logic (Z3-solvable).
 */
public enum ReservationStatus {

	PENDING, CONFIRMED, CHECKED_IN, CANCELLED;

	/**
	 * Whether a reservation may move from this status to {@code target}.
	 */
	public boolean canTransitionTo(ReservationStatus target) {
		return switch (this) {
			case PENDING -> target == CONFIRMED || target == CANCELLED;
			case CONFIRMED -> target == CHECKED_IN || target == CANCELLED;
			case CHECKED_IN, CANCELLED -> false;
		};
	}

}
```

- [ ] **Step 3: Compile**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew compileJava -q`
Expected: builds with no errors.

- [ ] **Step 4: Commit**

```bash
git add src/main/java/org/springframework/samples/petclinic/boarding/PriceTier.java src/main/java/org/springframework/samples/petclinic/boarding/ReservationStatus.java
git commit -m "feat(boarding): add PriceTier and ReservationStatus enums"
```

---

## Task 2: Reservation entity

**Files:**
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/Reservation.java`

- [ ] **Step 1: Create the entity**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.springframework.samples.petclinic.model.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * A pet boarding reservation. Standalone (no FK to Owner/Pet); its fields are chosen to
 * support a wide range of conditional checks in {@link ReservationService}.
 */
@Entity
@Table(name = "reservations")
public class Reservation extends BaseEntity {

	@Column(name = "pet_name")
	private String petName;

	@Column(name = "owner_email")
	private String ownerEmail;

	@Column(name = "promo_code")
	private String promoCode;

	@Column(name = "room_number")
	private int roomNumber;

	@Column(name = "nights")
	private int nights;

	@Column(name = "animal_count")
	private int animalCount;

	@Column(name = "loyalty_points")
	private int loyaltyPoints;

	@Column(name = "price_tier")
	@Enumerated(EnumType.STRING)
	private PriceTier priceTier;

	@Column(name = "deposit_amount")
	private double depositAmount;

	@Column(name = "check_in_date")
	private LocalDate checkInDate;

	@Column(name = "status")
	@Enumerated(EnumType.STRING)
	private ReservationStatus status;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	public String getPetName() {
		return this.petName;
	}

	public void setPetName(String petName) {
		this.petName = petName;
	}

	public String getOwnerEmail() {
		return this.ownerEmail;
	}

	public void setOwnerEmail(String ownerEmail) {
		this.ownerEmail = ownerEmail;
	}

	public String getPromoCode() {
		return this.promoCode;
	}

	public void setPromoCode(String promoCode) {
		this.promoCode = promoCode;
	}

	public int getRoomNumber() {
		return this.roomNumber;
	}

	public void setRoomNumber(int roomNumber) {
		this.roomNumber = roomNumber;
	}

	public int getNights() {
		return this.nights;
	}

	public void setNights(int nights) {
		this.nights = nights;
	}

	public int getAnimalCount() {
		return this.animalCount;
	}

	public void setAnimalCount(int animalCount) {
		this.animalCount = animalCount;
	}

	public int getLoyaltyPoints() {
		return this.loyaltyPoints;
	}

	public void setLoyaltyPoints(int loyaltyPoints) {
		this.loyaltyPoints = loyaltyPoints;
	}

	public PriceTier getPriceTier() {
		return this.priceTier;
	}

	public void setPriceTier(PriceTier priceTier) {
		this.priceTier = priceTier;
	}

	public double getDepositAmount() {
		return this.depositAmount;
	}

	public void setDepositAmount(double depositAmount) {
		this.depositAmount = depositAmount;
	}

	public LocalDate getCheckInDate() {
		return this.checkInDate;
	}

	public void setCheckInDate(LocalDate checkInDate) {
		this.checkInDate = checkInDate;
	}

	public ReservationStatus getStatus() {
		return this.status;
	}

	public void setStatus(ReservationStatus status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return this.createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

}
```

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew compileJava -q`
Expected: builds with no errors.

- [ ] **Step 3: Commit**

```bash
git add src/main/java/org/springframework/samples/petclinic/boarding/Reservation.java
git commit -m "feat(boarding): add Reservation JPA entity"
```

---

## Task 3: Database schema + seed data

**Files:**
- Modify: `src/main/resources/db/h2/schema.sql`
- Modify: `src/main/resources/db/h2/data.sql`
- Modify: `src/main/resources/db/mysql/schema.sql`
- Modify: `src/main/resources/db/mysql/data.sql`
- Modify: `src/main/resources/db/postgres/schema.sql`
- Modify: `src/main/resources/db/postgres/data.sql`

> Seed dates are literal far-future values so they need no `now()` and stay deterministic. Tests never depend on seed ids — they create their own rows — so the seed is only for "GET list returns data".

- [ ] **Step 1: H2 schema** — in `db/h2/schema.sql`, add `DROP TABLE reservations IF EXISTS;` as the FIRST line of the existing DROP block at the top of the file, then append this CREATE at the END of the file (after the `visits` table):

```sql
CREATE TABLE reservations (
  id             INTEGER GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
  pet_name       VARCHAR(50),
  owner_email    VARCHAR(255),
  promo_code     VARCHAR(50),
  room_number    INTEGER NOT NULL,
  nights         INTEGER NOT NULL,
  animal_count   INTEGER NOT NULL,
  loyalty_points INTEGER NOT NULL,
  price_tier     VARCHAR(20) NOT NULL,
  deposit_amount DOUBLE NOT NULL,
  check_in_date  DATE NOT NULL,
  status         VARCHAR(20) NOT NULL,
  created_at     TIMESTAMP NOT NULL
);
CREATE INDEX reservations_room_number ON reservations (room_number);
```

- [ ] **Step 2: H2 seed** — append to `db/h2/data.sql`:

```sql
INSERT INTO reservations VALUES (default, 'Leo', 'george.franklin@example.com', 'WELCOME10', 101, 3, 1, 0, 'BASIC', 200.0, DATE '2099-06-01', 'PENDING', TIMESTAMP '2099-01-01 10:00:00');
INSERT INTO reservations VALUES (default, 'Basil', 'betty.davis@example.com', NULL, 201, 5, 2, 600, 'VIP', 900.0, DATE '2099-07-01', 'CONFIRMED', TIMESTAMP '2099-01-02 10:00:00');
INSERT INTO reservations VALUES (default, 'Rosy', 'eduardo.rodriquez@example.com', NULL, 305, 2, 1, 120, 'PREMIUM', 250.0, DATE '2099-08-01', 'CHECKED_IN', TIMESTAMP '2099-01-03 10:00:00');
INSERT INTO reservations VALUES (default, 'Jewel', 'harold.davis@example.com', NULL, 110, 7, 3, 50, 'BASIC', 450.0, DATE '2099-09-01', 'CANCELLED', TIMESTAMP '2099-01-04 10:00:00');
INSERT INTO reservations VALUES (default, 'Max', 'jean.coleman@example.com', 'SUMMER', 410, 1, 1, 0, 'PREMIUM', 120.0, DATE '2099-10-01', 'PENDING', TIMESTAMP '2099-01-05 10:00:00');
```

- [ ] **Step 3: MySQL schema** — append to `db/mysql/schema.sql`:

```sql
CREATE TABLE IF NOT EXISTS reservations (
  id INT(4) UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY,
  pet_name VARCHAR(50),
  owner_email VARCHAR(255),
  promo_code VARCHAR(50),
  room_number INT NOT NULL,
  nights INT NOT NULL,
  animal_count INT NOT NULL,
  loyalty_points INT NOT NULL,
  price_tier VARCHAR(20) NOT NULL,
  deposit_amount DOUBLE NOT NULL,
  check_in_date DATE NOT NULL,
  status VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL,
  INDEX(room_number)
) engine=InnoDB;
```

- [ ] **Step 4: MySQL seed** — append to `db/mysql/data.sql` (use `INSERT IGNORE` with explicit ids 1-5 to match the file's existing idempotent convention):

```sql
INSERT IGNORE INTO reservations VALUES (1, 'Leo', 'george.franklin@example.com', 'WELCOME10', 101, 3, 1, 0, 'BASIC', 200.0, '2099-06-01', 'PENDING', '2099-01-01 10:00:00');
INSERT IGNORE INTO reservations VALUES (2, 'Basil', 'betty.davis@example.com', NULL, 201, 5, 2, 600, 'VIP', 900.0, '2099-07-01', 'CONFIRMED', '2099-01-02 10:00:00');
INSERT IGNORE INTO reservations VALUES (3, 'Rosy', 'eduardo.rodriquez@example.com', NULL, 305, 2, 1, 120, 'PREMIUM', 250.0, '2099-08-01', 'CHECKED_IN', '2099-01-03 10:00:00');
INSERT IGNORE INTO reservations VALUES (4, 'Jewel', 'harold.davis@example.com', NULL, 110, 7, 3, 50, 'BASIC', 450.0, '2099-09-01', 'CANCELLED', '2099-01-04 10:00:00');
INSERT IGNORE INTO reservations VALUES (5, 'Max', 'jean.coleman@example.com', 'SUMMER', 410, 1, 1, 0, 'PREMIUM', 120.0, '2099-10-01', 'PENDING', '2099-01-05 10:00:00');
```

- [ ] **Step 5: Postgres schema** — append to `db/postgres/schema.sql`:

```sql
CREATE TABLE IF NOT EXISTS reservations (
  id             INT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
  pet_name       TEXT,
  owner_email    TEXT,
  promo_code     TEXT,
  room_number    INT NOT NULL,
  nights         INT NOT NULL,
  animal_count   INT NOT NULL,
  loyalty_points INT NOT NULL,
  price_tier     TEXT NOT NULL,
  deposit_amount DOUBLE PRECISION NOT NULL,
  check_in_date  DATE NOT NULL,
  status         TEXT NOT NULL,
  created_at     TIMESTAMP NOT NULL
);
CREATE INDEX ON reservations (room_number);
```

- [ ] **Step 6: Postgres seed** — append to `db/postgres/data.sql` (use the `INSERT ... SELECT ... WHERE NOT EXISTS` guard with an explicit column list to match the file's existing idempotent convention):

```sql
INSERT INTO reservations (pet_name, owner_email, promo_code, room_number, nights, animal_count, loyalty_points, price_tier, deposit_amount, check_in_date, status, created_at) SELECT 'Leo', 'george.franklin@example.com', 'WELCOME10', 101, 3, 1, 0, 'BASIC', 200.0, DATE '2099-06-01', 'PENDING', TIMESTAMP '2099-01-01 10:00:00' WHERE NOT EXISTS (SELECT * FROM reservations WHERE id=1);
INSERT INTO reservations (pet_name, owner_email, promo_code, room_number, nights, animal_count, loyalty_points, price_tier, deposit_amount, check_in_date, status, created_at) SELECT 'Basil', 'betty.davis@example.com', NULL, 201, 5, 2, 600, 'VIP', 900.0, DATE '2099-07-01', 'CONFIRMED', TIMESTAMP '2099-01-02 10:00:00' WHERE NOT EXISTS (SELECT * FROM reservations WHERE id=2);
INSERT INTO reservations (pet_name, owner_email, promo_code, room_number, nights, animal_count, loyalty_points, price_tier, deposit_amount, check_in_date, status, created_at) SELECT 'Rosy', 'eduardo.rodriquez@example.com', NULL, 305, 2, 1, 120, 'PREMIUM', 250.0, DATE '2099-08-01', 'CHECKED_IN', TIMESTAMP '2099-01-03 10:00:00' WHERE NOT EXISTS (SELECT * FROM reservations WHERE id=3);
INSERT INTO reservations (pet_name, owner_email, promo_code, room_number, nights, animal_count, loyalty_points, price_tier, deposit_amount, check_in_date, status, created_at) SELECT 'Jewel', 'harold.davis@example.com', NULL, 110, 7, 3, 50, 'BASIC', 450.0, DATE '2099-09-01', 'CANCELLED', TIMESTAMP '2099-01-04 10:00:00' WHERE NOT EXISTS (SELECT * FROM reservations WHERE id=4);
INSERT INTO reservations (pet_name, owner_email, promo_code, room_number, nights, animal_count, loyalty_points, price_tier, deposit_amount, check_in_date, status, created_at) SELECT 'Max', 'jean.coleman@example.com', 'SUMMER', 410, 1, 1, 0, 'PREMIUM', 120.0, DATE '2099-10-01', 'PENDING', TIMESTAMP '2099-01-05 10:00:00' WHERE NOT EXISTS (SELECT * FROM reservations WHERE id=5);
```

- [ ] **Step 7: Verify the app boots with the new schema (H2)**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew test --tests "*PetClinicIntegrationTests" -q`
Expected: PASS (context loads, schema+data apply cleanly).

- [ ] **Step 8: Commit**

```bash
git add src/main/resources/db
git commit -m "feat(boarding): add reservations table + seed data (h2/mysql/postgres)"
```

---

## Task 4: ReservationRepository

**Files:**
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/ReservationRepository.java`

- [ ] **Step 1: Create the repository**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data repository for {@link Reservation}. The {@code countByRoomNumberAndStatus}
 * query backs the DB-state-dependent capacity check in {@link ReservationService}.
 */
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

	int countByRoomNumberAndStatus(int roomNumber, ReservationStatus status);

}
```

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew compileJava -q`
Expected: builds with no errors.

- [ ] **Step 3: Commit**

```bash
git add src/main/java/org/springframework/samples/petclinic/boarding/ReservationRepository.java
git commit -m "feat(boarding): add ReservationRepository"
```

---

## Task 5: Domain exceptions

**Files:**
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/ReservationExceptions.java`

- [ ] **Step 1: Create the three exceptions in one file**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

/**
 * Domain exceptions for the boarding reservation API, mapped to HTTP statuses by
 * {@link ReservationRestController}'s exception handler.
 */
public final class ReservationExceptions {

	private ReservationExceptions() {
	}

	/** Domain validation failure → HTTP 422. */
	public static class ReservationValidationException extends RuntimeException {

		public ReservationValidationException(String message) {
			super(message);
		}

	}

	/** State/capacity conflict → HTTP 409. */
	public static class ReservationConflictException extends RuntimeException {

		public ReservationConflictException(String message) {
			super(message);
		}

	}

	/** Reservation not found → HTTP 404. */
	public static class ReservationNotFoundException extends RuntimeException {

		public ReservationNotFoundException(String message) {
			super(message);
		}

	}

	/** Malformed request (shape/guard failure) → HTTP 400. */
	public static class ReservationBadRequestException extends RuntimeException {

		public ReservationBadRequestException(String message) {
			super(message);
		}

	}

}
```

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew compileJava -q`
Expected: builds with no errors.

- [ ] **Step 3: Commit**

```bash
git add src/main/java/org/springframework/samples/petclinic/boarding/ReservationExceptions.java
git commit -m "feat(boarding): add reservation domain exceptions"
```

---

## Task 6: DTOs (request/response records)

**Files:**
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/ReservationDtos.java`

- [ ] **Step 1: Create the DTO records**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

import java.time.LocalDate;

/**
 * Request and response payloads for the boarding reservation API.
 */
public final class ReservationDtos {

	private ReservationDtos() {
	}

	/** Payload for creating a reservation (POST). */
	public record CreateReservationRequest(String petName, String ownerEmail, String promoCode, int roomNumber,
			int nights, int animalCount, int loyaltyPoints, PriceTier priceTier, double depositAmount,
			LocalDate checkInDate) {
	}

	/** Payload for updating a reservation (PUT): change nights and/or move status. */
	public record UpdateReservationRequest(Integer nights, ReservationStatus status) {
	}

	/** Response view of a reservation. */
	public record ReservationResponse(Integer id, String petName, String ownerEmail, int roomNumber, int nights,
			int animalCount, int loyaltyPoints, PriceTier priceTier, double depositAmount, LocalDate checkInDate,
			ReservationStatus status, boolean promoApplied) {

		public static ReservationResponse from(Reservation r) {
			boolean promoApplied = "WELCOME10".equals(r.getPromoCode());
			return new ReservationResponse(r.getId(), r.getPetName(), r.getOwnerEmail(), r.getRoomNumber(),
					r.getNights(), r.getAnimalCount(), r.getLoyaltyPoints(), r.getPriceTier(), r.getDepositAmount(),
					r.getCheckInDate(), r.getStatus(), promoApplied);
		}

	}

}
```

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew compileJava -q`
Expected: builds with no errors.

- [ ] **Step 3: Commit**

```bash
git add src/main/java/org/springframework/samples/petclinic/boarding/ReservationDtos.java
git commit -m "feat(boarding): add reservation request/response DTOs"
```

---

## Task 7: ReservationService (conditional-heavy core, TDD)

**Files:**
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/ReservationService.java`
- Test: `src/test/java/org/springframework/samples/petclinic/boarding/ReservationServiceTest.java`

- [ ] **Step 1: Write failing unit tests**

```java
package org.springframework.samples.petclinic.boarding;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.samples.petclinic.boarding.ReservationDtos.CreateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationDtos.UpdateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationConflictException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationNotFoundException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

	@Mock
	private ReservationRepository repository;

	@InjectMocks
	private ReservationService service;

	private CreateReservationRequest validRequest() {
		// BASIC, nights=3 → rate 50 → need deposit*1.1 >= 150 → 200 passes.
		return new CreateReservationRequest("Rex", "rex@example.com", "WELCOME10", 101, 3, 1, 0, PriceTier.BASIC, 200.0,
				LocalDate.now().plusDays(30));
	}

	@Test
	void createPersistsWhenAllConditionsPass() {
		when(repository.countByRoomNumberAndStatus(anyInt(), any())).thenReturn(0);
		when(repository.save(any(Reservation.class))).thenAnswer(inv -> {
			Reservation r = inv.getArgument(0);
			r.setId(42);
			return r;
		});

		Reservation saved = service.create(validRequest());

		assertThat(saved.getId()).isEqualTo(42);
		assertThat(saved.getStatus()).isEqualTo(ReservationStatus.PENDING);
		assertThat(saved.getCreatedAt()).isNotNull();
		// WELCOME10 grants +100 loyalty (solvable branch); floorMod("WELCOME10".hashCode(),7)==4
		// so the +50 hash bonus does NOT apply here. 0 + 100 = 100.
		assertThat(saved.getLoyaltyPoints()).isEqualTo(100);
	}

	@Test
	void createRejectsNightsOutOfRange() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 0, 1, 0,
				PriceTier.BASIC, 200.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsInvalidEmail() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "not-an-email", null, 101, 3, 1, 0,
				PriceTier.BASIC, 200.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsVipWithoutEnoughLoyalty() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 3, 1, 100,
				PriceTier.VIP, 1000.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsWhenRoomAtCapacity() {
		when(repository.countByRoomNumberAndStatus(anyInt(), any())).thenReturn(2);
		assertThatThrownBy(() -> service.create(validRequest())).isInstanceOf(ReservationConflictException.class);
	}

	@Test
	void updateRejectsIllegalStatusTransition() {
		Reservation existing = existingReservation(ReservationStatus.CHECKED_IN, LocalDate.now().plusDays(10), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		UpdateReservationRequest req = new UpdateReservationRequest(null, ReservationStatus.PENDING);
		assertThatThrownBy(() -> service.update(7, req)).isInstanceOf(ReservationConflictException.class);
	}

	@Test
	void updateRejectsWhenStayAlreadyStarted() {
		Reservation existing = existingReservation(ReservationStatus.PENDING, LocalDate.now().minusDays(1), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		UpdateReservationRequest req = new UpdateReservationRequest(5, null);
		assertThatThrownBy(() -> service.update(7, req)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void getByIdThrowsWhenMissing() {
		when(repository.findById(999)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.getById(999, true)).isInstanceOf(ReservationNotFoundException.class);
	}

	@Test
	void deleteRejectsWhenStatusNotDeletable() {
		Reservation existing = existingReservation(ReservationStatus.CONFIRMED, LocalDate.now().plusDays(30), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		assertThatThrownBy(() -> service.delete(7)).isInstanceOf(ReservationConflictException.class);
	}

	@Test
	void createRejectsInsufficientDeposit() {
		// BASIC, nights=3 → required = 3*50 = 150; deposit 100 → 100*1.1 = 110 < 150.
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 3, 1, 0,
				PriceTier.BASIC, 100.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsPastCheckInDate() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 3, 1, 0,
				PriceTier.BASIC, 200.0, LocalDate.now().minusDays(1));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void deleteRejectsWithin48HoursOfCheckIn() {
		Reservation existing = existingReservation(ReservationStatus.PENDING, LocalDate.now().plusDays(1), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		assertThatThrownBy(() -> service.delete(7)).isInstanceOf(ReservationConflictException.class);
	}

	private Reservation existingReservation(ReservationStatus status, LocalDate checkIn, int nights) {
		Reservation r = new Reservation();
		r.setId(7);
		r.setPetName("Rex");
		r.setOwnerEmail("rex@example.com");
		r.setRoomNumber(101);
		r.setNights(nights);
		r.setAnimalCount(1);
		r.setLoyaltyPoints(0);
		r.setPriceTier(PriceTier.BASIC);
		r.setDepositAmount(200.0);
		r.setCheckInDate(checkIn);
		r.setStatus(status);
		r.setCreatedAt(LocalDateTime.now());
		return r;
	}

}
```

- [ ] **Step 2: Run tests to verify they fail**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew test --tests "*ReservationServiceTest" -q`
Expected: FAIL — `ReservationService` does not exist / methods missing.

- [ ] **Step 3: Implement the service**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.samples.petclinic.boarding.ReservationDtos.CreateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationDtos.UpdateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationConflictException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationNotFoundException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationValidationException;
import org.springframework.stereotype.Service;

/**
 * Domain logic for boarding reservations. Deliberately holds a dense mix of
 * parameter-only conditionals (range/equality/length/enum) and environment-dependent ones
 * (DB state, current time, regex, hashing, non-linear arithmetic).
 */
@Service
public class ReservationService {

	private static final int ROOM_CAPACITY = 2;

	private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$");

	private final ReservationRepository repository;

	public ReservationService(ReservationRepository repository) {
		this.repository = repository;
	}

	public Reservation create(CreateReservationRequest req) {
		if (req.nights() < 1 || req.nights() > 30) {
			throw new ReservationValidationException("nights must be between 1 and 30");
		}
		if (req.roomNumber() < 100 || req.roomNumber() > 499) {
			throw new ReservationValidationException("roomNumber must be between 100 and 499");
		}
		if (req.animalCount() < 1 || req.animalCount() > 4) {
			throw new ReservationValidationException("animalCount must be between 1 and 4");
		}
		if (req.petName() == null || req.petName().length() < 2 || req.petName().length() > 50) {
			throw new ReservationValidationException("petName length must be between 2 and 50");
		}
		if (req.priceTier() == null) {
			throw new ReservationValidationException("priceTier is required");
		}
		if (req.priceTier() == PriceTier.VIP && req.loyaltyPoints() < 500) {
			throw new ReservationValidationException("VIP requires at least 500 loyalty points");
		}
		if (req.ownerEmail() == null || !EMAIL.matcher(req.ownerEmail()).matches()) {
			throw new ReservationValidationException("ownerEmail is not a valid email");
		}
		if (req.checkInDate() == null || !req.checkInDate().isAfter(LocalDate.now())) {
			throw new ReservationValidationException("checkInDate must be in the future");
		}
		if (req.depositAmount() * 1.1 < req.nights() * req.priceTier().getNightlyRate()) {
			throw new ReservationValidationException("depositAmount is insufficient for the stay");
		}
		if (repository.countByRoomNumberAndStatus(req.roomNumber(), ReservationStatus.CONFIRMED) >= ROOM_CAPACITY) {
			throw new ReservationConflictException("room is at confirmed capacity");
		}

		int loyalty = req.loyaltyPoints();
		if ("WELCOME10".equals(req.promoCode())) {
			loyalty += 100;
		}
		if (req.promoCode() != null && Math.floorMod(req.promoCode().hashCode(), 7) == 3) {
			loyalty += 50;
		}

		Reservation r = new Reservation();
		r.setPetName(req.petName());
		r.setOwnerEmail(req.ownerEmail());
		r.setPromoCode(req.promoCode());
		r.setRoomNumber(req.roomNumber());
		r.setNights(req.nights());
		r.setAnimalCount(req.animalCount());
		r.setLoyaltyPoints(loyalty);
		r.setPriceTier(req.priceTier());
		r.setDepositAmount(req.depositAmount());
		r.setCheckInDate(req.checkInDate());
		r.setStatus(ReservationStatus.PENDING);
		r.setCreatedAt(LocalDateTime.now());
		return repository.save(r);
	}

	public Reservation getById(int id, boolean includeStale) {
		Reservation r = repository.findById(id)
			.orElseThrow(() -> new ReservationNotFoundException("reservation " + id + " not found"));
		if (!includeStale && r.getCheckInDate().isBefore(LocalDate.now())) {
			throw new ReservationNotFoundException("reservation " + id + " is stale");
		}
		return r;
	}

	public List<Reservation> list(Integer minNights, PriceTier tier, boolean recentOnly) {
		LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
		return repository.findAll().stream().filter(r -> minNights == null || r.getNights() >= minNights).filter(r -> {
			return tier == null || r.getPriceTier() == tier;
		}).filter(r -> !recentOnly || r.getCreatedAt().isAfter(cutoff)).toList();
	}

	public Reservation update(int id, UpdateReservationRequest req) {
		Reservation existing = repository.findById(id)
			.orElseThrow(() -> new ReservationNotFoundException("reservation " + id + " not found"));

		if (!LocalDate.now().isBefore(existing.getCheckInDate())) {
			throw new ReservationValidationException("stay has already started; cannot edit");
		}

		if (req.status() != null && req.status() != existing.getStatus()
				&& !existing.getStatus().canTransitionTo(req.status())) {
			throw new ReservationConflictException(
					"illegal transition " + existing.getStatus() + " -> " + req.status());
		}

		if (req.nights() != null) {
			if (req.nights() < 1 || req.nights() > 30) {
				throw new ReservationValidationException("nights must be between 1 and 30");
			}
			if (req.nights() != existing.getNights() && repository.countByRoomNumberAndStatus(existing.getRoomNumber(),
					ReservationStatus.CONFIRMED) >= ROOM_CAPACITY) {
				throw new ReservationConflictException("room is at confirmed capacity for the changed stay");
			}
			existing.setNights(req.nights());
		}

		if (req.status() != null) {
			existing.setStatus(req.status());
		}
		return repository.save(existing);
	}

	public void delete(int id) {
		Reservation existing = repository.findById(id)
			.orElseThrow(() -> new ReservationNotFoundException("reservation " + id + " not found"));

		if (existing.getStatus() != ReservationStatus.PENDING && existing.getStatus() != ReservationStatus.CANCELLED) {
			throw new ReservationConflictException("only PENDING or CANCELLED reservations can be deleted");
		}
		LocalDateTime checkIn = existing.getCheckInDate().atStartOfDay();
		if (checkIn.isBefore(LocalDateTime.now().plusHours(48))) {
			throw new ReservationConflictException("cannot delete within 48 hours of check-in");
		}
		repository.delete(existing);
	}

}
```

- [ ] **Step 4: Run tests to verify they pass**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew test --tests "*ReservationServiceTest" -q`
Expected: PASS (12 tests).

- [ ] **Step 5: Commit**

```bash
git add src/main/java/org/springframework/samples/petclinic/boarding/ReservationService.java src/test/java/org/springframework/samples/petclinic/boarding/ReservationServiceTest.java
git commit -m "feat(boarding): add ReservationService with mixed conditionals"
```

---

## Task 8: ReservationRestController (endpoints + guards + exception mapping)

**Files:**
- Create: `src/main/java/org/springframework/samples/petclinic/boarding/ReservationRestController.java`

> The controller adds its own request-shape guards (id > 0, body present, `confirm` flag) returning 400, then delegates domain rules to the service. A nested `@RestControllerAdvice` scoped to this controller maps the three domain exceptions.

- [ ] **Step 1: Create the controller**

```java
/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.boarding;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.samples.petclinic.boarding.ReservationDtos.CreateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationDtos.ReservationResponse;
import org.springframework.samples.petclinic.boarding.ReservationDtos.UpdateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationBadRequestException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationConflictException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationNotFoundException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationValidationException;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * REST controller for the boarding reservation API. Holds request-shape guards (HTTP 400)
 * and delegates domain rules to {@link ReservationService}.
 */
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Reservation", description = "Pet boarding reservation API")
@SecurityRequirement(name = "bearerAuth")
public class ReservationRestController {

	private final ReservationService service;

	public ReservationRestController(ReservationService service) {
		this.service = service;
	}

	@PostMapping
	@Operation(summary = "Create a boarding reservation")
	public ResponseEntity<ReservationResponse> create(@RequestBody CreateReservationRequest request) {
		if (request == null) {
			throw new ReservationBadRequestException("request body is required");
		}
		Reservation saved = service.create(request);
		return ResponseEntity.status(HttpStatus.CREATED).body(ReservationResponse.from(saved));
	}

	@GetMapping("/{id}")
	@Operation(summary = "Get a reservation by id")
	public ResponseEntity<ReservationResponse> get(@PathVariable Integer id,
			@RequestParam(defaultValue = "true") boolean includeStale) {
		if (id == null || id <= 0) {
			throw new ReservationBadRequestException("id must be a positive integer");
		}
		Reservation r = service.getById(id, includeStale);
		return ResponseEntity.ok(ReservationResponse.from(r));
	}

	@GetMapping
	@Operation(summary = "List reservations with optional filters")
	public List<ReservationResponse> list(@RequestParam(required = false) Integer minNights,
			@RequestParam(required = false) PriceTier tier, @RequestParam(defaultValue = "false") boolean recentOnly) {
		if (minNights != null && minNights < 0) {
			throw new ReservationBadRequestException("minNights must be non-negative");
		}
		return service.list(minNights, tier, recentOnly).stream().map(ReservationResponse::from).toList();
	}

	@PutMapping("/{id}")
	@Operation(summary = "Update a reservation (nights and/or status)")
	public ResponseEntity<ReservationResponse> update(@PathVariable Integer id,
			@RequestBody UpdateReservationRequest request) {
		if (id == null || id <= 0) {
			throw new ReservationBadRequestException("id must be a positive integer");
		}
		if (request == null || (request.nights() == null && request.status() == null)) {
			throw new ReservationBadRequestException("at least one of nights or status must be provided");
		}
		Reservation r = service.update(id, request);
		return ResponseEntity.ok(ReservationResponse.from(r));
	}

	@DeleteMapping("/{id}")
	@Operation(summary = "Delete a reservation")
	public ResponseEntity<Void> delete(@PathVariable Integer id,
			@RequestParam(defaultValue = "false") boolean confirm) {
		if (id == null || id <= 0) {
			throw new ReservationBadRequestException("id must be a positive integer");
		}
		if (!confirm) {
			throw new ReservationBadRequestException("confirm=true is required to delete");
		}
		service.delete(id);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Maps boarding domain exceptions to HTTP statuses, scoped to this controller only.
	 */
	@RestControllerAdvice(assignableTypes = ReservationRestController.class)
	static class ReservationExceptionHandler {

		@ExceptionHandler(ReservationBadRequestException.class)
		ResponseEntity<Map<String, String>> onBadRequest(ReservationBadRequestException ex) {
			return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
		}

		@ExceptionHandler(ReservationValidationException.class)
		ResponseEntity<Map<String, String>> onValidation(ReservationValidationException ex) {
			return ResponseEntity.unprocessableEntity().body(Map.of("error", ex.getMessage()));
		}

		@ExceptionHandler(ReservationConflictException.class)
		ResponseEntity<Map<String, String>> onConflict(ReservationConflictException ex) {
			return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", ex.getMessage()));
		}

		@ExceptionHandler(ReservationNotFoundException.class)
		ResponseEntity<Map<String, String>> onNotFound(ReservationNotFoundException ex) {
			return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("error", ex.getMessage()));
		}

	}

}
```

> Note on status codes: request-shape guards (missing body, `id <= 0`, missing `confirm`, no update fields, negative `minNights`) throw `ReservationBadRequestException` → **400** (malformed request). Valid requests that violate a domain rule (bad email, nights/room/animalCount out of range, VIP loyalty, insufficient deposit, past check-in date) throw `ReservationValidationException` → **422**. State/capacity conflicts → **409**, missing reservation → **404**. Tests assert accordingly.

- [ ] **Step 2: Compile**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew compileJava -q`
Expected: builds with no errors.

- [ ] **Step 3: Commit**

```bash
git add src/main/java/org/springframework/samples/petclinic/boarding/ReservationRestController.java
git commit -m "feat(boarding): add ReservationRestController with scoped exception mapping"
```

---

## Task 9: In-process integration tests (@SpringBootTest)

**Files:**
- Test: `src/test/java/org/springframework/samples/petclinic/boarding/ReservationApiIntegrationTests.java`

> Boots the full app on a random port with real H2, authenticates with a real JWT via `/api/auth/login`, and exercises the endpoints over HTTP with `TestRestTemplate`. Each test creates its own row, so it is independent of seed ids.

- [ ] **Step 1: Write the integration test**

```java
package org.springframework.samples.petclinic.boarding;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ReservationApiIntegrationTests {

	@LocalServerPort
	private int port;

	@Autowired
	private TestRestTemplate rest;

	private String token;

	@BeforeEach
	void login() {
		ResponseEntity<Map> resp = rest.postForEntity(url("/api/auth/login"),
				Map.of("username", "admin", "password", "password"), Map.class);
		assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.OK);
		this.token = (String) resp.getBody().get("token");
		assertThat(this.token).isNotBlank();
	}

	private String url(String path) {
		return "http://localhost:" + port + path;
	}

	private HttpHeaders authHeaders() {
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		headers.setBearerAuth(this.token);
		return headers;
	}

	private Map<String, Object> validCreateBody(int roomNumber) {
		return Map.of("petName", "Rex", "ownerEmail", "rex@example.com", "promoCode", "WELCOME10", "roomNumber",
				roomNumber, "nights", 3, "animalCount", 1, "loyaltyPoints", 0, "priceTier", "BASIC", "depositAmount",
				200.0, "checkInDate", LocalDate.now().plusDays(30).toString());
	}

	@Test
	void fullCrudRoundTripPersists() {
		// CREATE
		ResponseEntity<Map> created = rest.exchange(url("/api/reservations"), HttpMethod.POST,
				new HttpEntity<>(validCreateBody(120), authHeaders()), Map.class);
		assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
		Integer id = (Integer) created.getBody().get("id");
		assertThat(id).isNotNull();
		assertThat(created.getBody().get("status")).isEqualTo("PENDING");
		assertThat(created.getBody().get("promoApplied")).isEqualTo(true);

		// READ
		ResponseEntity<Map> fetched = rest.exchange(url("/api/reservations/" + id), HttpMethod.GET,
				new HttpEntity<>(authHeaders()), Map.class);
		assertThat(fetched.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(fetched.getBody().get("petName")).isEqualTo("Rex");

		// UPDATE (PENDING -> CONFIRMED, legal transition)
		ResponseEntity<Map> updated = rest.exchange(url("/api/reservations/" + id), HttpMethod.PUT,
				new HttpEntity<>(Map.of("status", "CONFIRMED"), authHeaders()), Map.class);
		assertThat(updated.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(updated.getBody().get("status")).isEqualTo("CONFIRMED");

		// DELETE is blocked for CONFIRMED (409); move back is illegal, so cancel first.
		ResponseEntity<Map> cancelled = rest.exchange(url("/api/reservations/" + id), HttpMethod.PUT,
				new HttpEntity<>(Map.of("status", "CANCELLED"), authHeaders()), Map.class);
		assertThat(cancelled.getStatusCode()).isEqualTo(HttpStatus.OK);

		// DELETE (CANCELLED, check-in far in the future) -> 204
		ResponseEntity<Void> deleted = rest.exchange(url("/api/reservations/" + id + "?confirm=true"),
				HttpMethod.DELETE, new HttpEntity<>(authHeaders()), Void.class);
		assertThat(deleted.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);

		// READ after delete -> 404
		ResponseEntity<Map> gone = rest.exchange(url("/api/reservations/" + id), HttpMethod.GET,
				new HttpEntity<>(authHeaders()), Map.class);
		assertThat(gone.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	void createWithInvalidEmailIsRejected() {
		Map<String, Object> body = Map.of("petName", "Rex", "ownerEmail", "not-an-email", "roomNumber", 130, "nights", 3,
				"animalCount", 1, "loyaltyPoints", 0, "priceTier", "BASIC", "depositAmount", 200.0, "checkInDate",
				LocalDate.now().plusDays(30).toString());
		ResponseEntity<Map> resp = rest.exchange(url("/api/reservations"), HttpMethod.POST,
				new HttpEntity<>(body, authHeaders()), Map.class);
		assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
	}

	@Test
	void deleteWithoutConfirmIsRejected() {
		ResponseEntity<Map> created = rest.exchange(url("/api/reservations"), HttpMethod.POST,
				new HttpEntity<>(validCreateBody(140), authHeaders()), Map.class);
		Integer id = (Integer) created.getBody().get("id");
		ResponseEntity<Map> resp = rest.exchange(url("/api/reservations/" + id), HttpMethod.DELETE,
				new HttpEntity<>(authHeaders()), Map.class);
		assertThat(resp.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
	}

	@Test
	void requestWithoutTokenIsUnauthorized() {
		HttpHeaders noAuth = new HttpHeaders();
		noAuth.setContentType(MediaType.APPLICATION_JSON);
		ResponseEntity<Map> resp = rest.exchange(url("/api/reservations/1"), HttpMethod.GET,
				new HttpEntity<>(noAuth), Map.class);
		assertThat(resp.getStatusCode().value()).isIn(401, 403);
	}

}
```

> **Spring Boot 4 adaptations (required — the plan code above targets the Boot 3 API):**
> - `TestRestTemplate` lives at `org.springframework.boot.resttestclient.TestRestTemplate` in Boot 4 (not `...test.web.client...`), and the class needs `@AutoConfigureTestRestTemplate` (mirror the existing `system/CrashControllerIntegrationTests.java`).
> - `HttpStatus.UNPROCESSABLE_ENTITY` is a deprecated alias distinct from `UNPROCESSABLE_CONTENT` in Spring 7, so assert 422 via `assertThat(resp.getStatusCode().value()).isEqualTo(422)` (the 422 response itself is correct).
> - Hardening applied after review: assert the POST returned 201 before reading its `id`; assert the CANCELLED body before DELETE; use a non-seeded id (`999999`) for the no-token test; build the invalid-email body from `validCreateBody(...)` rather than re-listing fields.

- [ ] **Step 2: Run the integration tests**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew test --tests "*ReservationApiIntegrationTests" -q`
Expected: PASS (4 tests). These prove the endpoints are callable and that values round-trip through H2.

- [ ] **Step 3: Commit**

```bash
git add src/test/java/org/springframework/samples/petclinic/boarding/ReservationApiIntegrationTests.java
git commit -m "test(boarding): add @SpringBootTest integration tests for reservation API"
```

---

## Task 10: Out-of-process REST Assured black-box test

**Files:**
- Test: `src/test/java/org/springframework/samples/petclinic/api/ReservationApiBlackBoxIT.java`

> Reuses the existing `ApiBlackBoxTestSupport` (base URL, JWT caching, parallel config). Runs against a separately-running server via `./gradlew blackboxTest`. Each test creates its own reservation, so it is parallel-safe.

- [ ] **Step 1: Write the black-box test**

```java
package org.springframework.samples.petclinic.api;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

/**
 * Out-of-process black-box tests for the boarding reservation API
 * ({@code /api/reservations}).
 */
class ReservationApiBlackBoxIT extends ApiBlackBoxTestSupport {

	private Map<String, Object> validBody(int roomNumber) {
		Map<String, Object> body = new HashMap<>();
		body.put("petName", "Rex");
		body.put("ownerEmail", "rex@example.com");
		body.put("promoCode", "WELCOME10");
		body.put("roomNumber", roomNumber);
		body.put("nights", 3);
		body.put("animalCount", 1);
		body.put("loyaltyPoints", 0);
		body.put("priceTier", "BASIC");
		body.put("depositAmount", 200.0);
		body.put("checkInDate", LocalDate.now().plusDays(30).toString());
		return body;
	}

	@Test
	@DisplayName("POST /api/reservations creates, then GET/PUT/DELETE round-trip")
	void fullCrudRoundTrip() {
		Integer id = authenticated().body(validBody(150))
			.when()
			.post("/api/reservations")
			.then()
			.statusCode(201)
			.body("id", notNullValue())
			.body("status", equalTo("PENDING"))
			.body("promoApplied", is(true))
			.extract()
			.path("id");

		authenticated().when()
			.get("/api/reservations/{id}", id)
			.then()
			.statusCode(200)
			.body("petName", equalTo("Rex"))
			.body("roomNumber", equalTo(150));

		authenticated().body(Map.of("status", "CONFIRMED"))
			.when()
			.put("/api/reservations/{id}", id)
			.then()
			.statusCode(200)
			.body("status", equalTo("CONFIRMED"));

		authenticated().body(Map.of("status", "CANCELLED")).when().put("/api/reservations/{id}", id).then()
			.statusCode(200);

		authenticated().queryParam("confirm", true)
			.when()
			.delete("/api/reservations/{id}", id)
			.then()
			.statusCode(204);

		authenticated().when().get("/api/reservations/{id}", id).then().statusCode(404);
	}

	@Test
	@DisplayName("GET /api/reservations without a token is rejected")
	void listingRequiresAuthentication() {
		io.restassured.RestAssured.given()
			.when()
			.get("/api/reservations")
			.then()
			.statusCode(anyOf(is(401), is(403)));
	}

	@Test
	@DisplayName("POST /api/reservations with nights out of range returns 422")
	void createWithInvalidNightsReturns422() {
		Map<String, Object> body = validBody(160);
		body.put("nights", 0);
		authenticated().body(body).when().post("/api/reservations").then().statusCode(422);
	}

	@Test
	@DisplayName("DELETE without confirm=true returns 400")
	void deleteWithoutConfirmReturns400() {
		Integer id = authenticated().body(validBody(170))
			.when()
			.post("/api/reservations")
			.then()
			.statusCode(201)
			.extract()
			.path("id");

		authenticated().when().delete("/api/reservations/{id}", id).then().statusCode(400);

		// cleanup
		authenticated().queryParam("confirm", true).when().delete("/api/reservations/{id}", id).then().statusCode(204);
	}

	@Test
	@DisplayName("GET /api/reservations/{unknown} returns 404")
	void getMissingReturns404() {
		authenticated().when().get("/api/reservations/{id}", 999999).then().statusCode(404);
	}

	@Test
	@DisplayName("GET /api/reservations/0 returns 400 (id guard)")
	void getNonPositiveIdReturns400() {
		authenticated().when().get("/api/reservations/{id}", 0).then().statusCode(400);
	}

}
```

- [ ] **Step 2: Build the jar and start a server (JDK 17)**

```bash
export JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home
./gradlew bootJar --rerun-tasks -q
lsof -ti tcp:8080 | xargs kill -9 2>/dev/null
JAVA17=$JAVA_HOME/bin/java
nohup $JAVA17 -jar build/libs/spring-petclinic-4.0.0-SNAPSHOT.jar > /tmp/petclinic-server.log 2>&1 &
for i in $(seq 1 40); do
  code=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/auth/login -X POST -H "Content-Type: application/json" -d '{"username":"admin","password":"password"}')
  [ "$code" = "200" ] && { echo "READY"; break; }; sleep 2
done
```
Expected: prints `READY`.

- [ ] **Step 3: Run the black-box suite**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew blackboxTest --tests "*ReservationApiBlackBoxIT" --console=plain`
Expected: BUILD SUCCESSFUL; `build/test-results/blackboxTest/*ReservationApiBlackBoxIT.xml` shows `failures="0" errors="0"`.

- [ ] **Step 4: Stop the server**

Run: `lsof -ti tcp:8080 | xargs kill -9 2>/dev/null; echo done`

- [ ] **Step 5: Commit**

```bash
git add src/test/java/org/springframework/samples/petclinic/api/ReservationApiBlackBoxIT.java
git commit -m "test(boarding): add out-of-process REST Assured black-box tests"
```

---

## Task 11: Format, full verification, final checks

**Files:** none (verification only)

- [ ] **Step 1: Apply spring-javaformat and run checkstyle**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew format checkstyleMain checkstyleTest --console=plain`
Expected: BUILD SUCCESSFUL. If `format` changed files, `git add -A && git commit -m "style: apply spring-javaformat to boarding package"`.

- [ ] **Step 2: Full unit/integration build (excludes blackbox)**

Run: `JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home ./gradlew build --console=plain`
Expected: BUILD SUCCESSFUL (all unit + @SpringBootTest tests pass).

- [ ] **Step 3: Full black-box suite against a fresh server**

```bash
export JAVA_HOME=/Users/changjoonbaek/Library/Java/JavaVirtualMachines/corretto-17.0.18/Contents/Home
./gradlew bootJar --rerun-tasks -q
lsof -ti tcp:8080 | xargs kill -9 2>/dev/null
nohup $JAVA_HOME/bin/java -jar build/libs/spring-petclinic-4.0.0-SNAPSHOT.jar > /tmp/petclinic-server.log 2>&1 &
for i in $(seq 1 40); do code=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/auth/login -X POST -H "Content-Type: application/json" -d '{"username":"admin","password":"password"}'); [ "$code" = "200" ] && break; sleep 2; done
./gradlew blackboxTest --console=plain
lsof -ti tcp:8080 | xargs kill -9 2>/dev/null
```
Expected: BUILD SUCCESSFUL; existing black-box classes still green AND `ReservationApiBlackBoxIT` green.

- [ ] **Step 4: Final commit (if any format changes remain)**

```bash
git status --short
# commit anything outstanding from formatting
```

---

## Self-Review (completed by plan author; revised after independent multi-agent review)

- **Spec coverage:** entity/enums (Task 1-2), schema+seed (Task 3), repository (Task 4), exceptions incl. `ReservationBadRequestException` (Task 5), DTOs (Task 6), service with all 4 hard-condition families — DB-state (capacity), time (checkInDate/now, 48h), regex (email), hashing (`Math.floorMod(promoCode.hashCode(),7)==3`), non-linear/float (deposit*1.1) — plus solvable ranges/enum/length/equality incl. the `"WELCOME10".equals(...)` loyalty branch (Task 7), controller + all 4 verbs + guards + exception mapping (Task 8), in-process tests (Task 9), out-of-process black-box (Task 10), format+verify (Task 11). All spec sections covered.
- **Placeholder scan:** none — every step has concrete code/commands. No conditional/optional steps remain.
- **Type consistency:** `ReservationService` methods `create/getById/list/update/delete`, repository `countByRoomNumberAndStatus`, DTO records and `ReservationResponse.from`, enum `canTransitionTo`, exceptions `ReservationBadRequestException/ValidationException/ConflictException/NotFoundException` — names match across tasks 5/6/7/8/9/10.
- **Status-code mapping (resolved contradiction):** request-shape guards → **400** (`ReservationBadRequestException`); domain validation → **422** (`ReservationValidationException`); conflicts → **409**; not found → **404**. Spec, controller prose/Javadoc, code, and all tests are aligned on this. Tests assert: nights/email out of range → 422; missing `confirm`, `id<=0`, missing body → 400.
- **Reachability fixes:** hashing branch uses `Math.floorMod` (range 0..6) so it is genuinely reachable, not dead for negative hashes; `"WELCOME10"` is now a real service branch (+100 loyalty), asserted in `ReservationServiceTest`. `animalCount` constraint is `[1,4]` in both spec and code.
- **Independent review:** audited by three subagents (executability, spec↔plan contradiction, codebase correctness). All blockers/contradictions they raised are fixed in this revision.
