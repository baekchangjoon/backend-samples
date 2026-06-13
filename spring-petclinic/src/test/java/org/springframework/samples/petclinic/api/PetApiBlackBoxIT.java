package org.springframework.samples.petclinic.api;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.is;

/**
 * Black-box tests for the pet API ({@code /api/pets}).
 */
class PetApiBlackBoxIT extends ApiBlackBoxTestSupport {

	@Test
	@DisplayName("GET /api/pets/1 without a token is rejected")
	void readingPetsRequiresAuthentication() {
		given().when().get("/api/pets/{id}", 1).then().statusCode(anyOf(is(401), is(403)));
	}

	@Test
	@DisplayName("GET /api/pets/types returns the seeded pet types")
	void getPetTypes() {
		authenticated().when()
			.get("/api/pets/types")
			.then()
			.statusCode(200)
			.body("size()", greaterThanOrEqualTo(6))
			.body("name", hasItems("cat", "dog"));
	}

	@Test
	@DisplayName("GET /api/pets/1 returns Leo the cat")
	void getPetById() {
		authenticated().when()
			.get("/api/pets/{id}", 1)
			.then()
			.statusCode(200)
			.body("id", equalTo(1))
			.body("name", equalTo("Leo"))
			.body("type.name", equalTo("cat"));
	}

	@Test
	@DisplayName("GET /api/pets/{unknown} returns 404")
	void getMissingPetReturns404() {
		authenticated().when().get("/api/pets/{id}", 99999).then().statusCode(404);
	}

	@Test
	@DisplayName("POST /api/pets?ownerId=1 creates a pet for an owner and echoes it back")
	void createPet() {
		Map<String, Object> body = Map.of("name", "Buddy", "birthDate", "2020-01-01", "type",
				Map.of("id", 1, "name", "cat"));

		// 201 echoes the submitted request object, not the persisted entity,
		// so the response body carries no generated id.
		authenticated().queryParam("ownerId", 1)
			.body(body)
			.when()
			.post("/api/pets")
			.then()
			.statusCode(201)
			.body("name", equalTo("Buddy"))
			.body("birthDate", equalTo("2020-01-01"))
			.body("type.name", equalTo("cat"));
	}

}
