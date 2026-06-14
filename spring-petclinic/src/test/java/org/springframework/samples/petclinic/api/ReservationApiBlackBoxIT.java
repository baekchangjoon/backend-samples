package org.springframework.samples.petclinic.api;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

/**
 * Out-of-process black-box tests for the boarding reservation API
 * ({@code /api/reservations}).
 */
class ReservationApiBlackBoxIT extends ApiBlackBoxTestSupport {

	private Integer createdId;

	@AfterEach
	void cleanupCreatedReservation() {
		if (this.createdId != null) {
			try {
				authenticated().body(Map.of("status", "CANCELLED")).put("/api/reservations/{id}", this.createdId);
				authenticated().queryParam("confirm", true).delete("/api/reservations/{id}", this.createdId);
			}
			catch (Exception ignored) {
				// best-effort cleanup; ignore failures (row may already be gone)
			}
		}
	}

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
		this.createdId = id;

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
			.statusCode(200).body("status", equalTo("CANCELLED"));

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
		given().when()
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
		this.createdId = id;

		authenticated().when().delete("/api/reservations/{id}", id).then().statusCode(400);

		// cleanup
		authenticated().queryParam("confirm", true).when().delete("/api/reservations/{id}", id).then().statusCode(204);
	}

	@Test
	@DisplayName("GET /api/reservations/{unknown} returns 404")
	void getMissingReturns404() {
		authenticated().when().get("/api/reservations/{id}", 99999).then().statusCode(404);
	}

	@Test
	@DisplayName("GET /api/reservations/0 returns 400 (id guard)")
	void getNonPositiveIdReturns400() {
		authenticated().when().get("/api/reservations/{id}", 0).then().statusCode(400);
	}

}
