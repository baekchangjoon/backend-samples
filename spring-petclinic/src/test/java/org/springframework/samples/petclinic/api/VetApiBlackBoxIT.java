package org.springframework.samples.petclinic.api;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;

/**
 * Black-box tests for the veterinarian API ({@code /api/vets}).
 */
class VetApiBlackBoxIT extends ApiBlackBoxTestSupport {

	@Test
	@DisplayName("GET /api/vets without a token is rejected")
	void listingVetsRequiresAuthentication() {
		given().when().get("/api/vets").then().statusCode(anyOf(is(401), is(403)));
	}

	@Test
	@DisplayName("GET /api/vets returns the seeded veterinarians")
	void listAllVets() {
		authenticated().when()
			.get("/api/vets")
			.then()
			.statusCode(200)
			.body("size()", greaterThanOrEqualTo(6))
			.body("lastName", hasItem("Carter"));
	}

	@Test
	@DisplayName("GET /api/vets?specialty=surgery filters by specialty")
	void filterVetsBySpecialty() {
		authenticated().queryParam("specialty", "surgery")
			.when()
			.get("/api/vets")
			.then()
			.statusCode(200)
			.body("size()", greaterThanOrEqualTo(1))
			.body("specialties.name.flatten()", hasItem("surgery"));
	}

	@Test
	@DisplayName("GET /api/vets/3 returns Linda Douglas with her specialties")
	void getVetById() {
		authenticated().when()
			.get("/api/vets/{id}", 3)
			.then()
			.statusCode(200)
			.body("id", equalTo(3))
			.body("firstName", equalTo("Linda"))
			.body("lastName", equalTo("Douglas"))
			.body("specialties.name", hasItem("surgery"));
	}

	@Test
	@DisplayName("GET /api/vets/{unknown} returns 200 with an empty body (documented behavior)")
	void getMissingVetReturnsEmptyBody() {
		String body = authenticated().when().get("/api/vets/{id}", 99999).then().statusCode(200).extract().asString();

		org.assertj.core.api.Assertions.assertThat(body).isBlank();
	}

}
