package org.springframework.samples.petclinic.api;

import java.util.Map;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

/**
 * Black-box tests for the owner API ({@code /api/owners}).
 */
class OwnerApiBlackBoxIT extends ApiBlackBoxTestSupport {

	@Test
	@DisplayName("GET /api/owners without a token is rejected")
	void listingOwnersRequiresAuthentication() {
		given().when().get("/api/owners").then().statusCode(anyOf(is(401), is(403)));
	}

	@Test
	@DisplayName("GET /api/owners returns the seeded owners")
	void listAllOwners() {
		authenticated().when()
			.get("/api/owners")
			.then()
			.statusCode(200)
			.body("size()", greaterThanOrEqualTo(10))
			.body("lastName", hasItem("Franklin"));
	}

	@Test
	@DisplayName("GET /api/owners?lastName=Davis filters by last name")
	void filterOwnersByLastName() {
		authenticated().queryParam("lastName", "Davis")
			.when()
			.get("/api/owners")
			.then()
			.statusCode(200)
			.body("size()", greaterThanOrEqualTo(2))
			.body("lastName", everyItem(equalTo("Davis")));
	}

	@Test
	@DisplayName("GET /api/owners/1 returns George Franklin and his pets")
	void getOwnerById() {
		authenticated().when()
			.get("/api/owners/{id}", 1)
			.then()
			.statusCode(200)
			.body("id", equalTo(1))
			.body("firstName", equalTo("George"))
			.body("lastName", equalTo("Franklin"))
			.body("pets.name", hasItem("Leo"));
	}

	@Test
	@DisplayName("GET /api/owners/{unknown} returns 404")
	void getMissingOwnerReturns404() {
		authenticated().when().get("/api/owners/{id}", 99999).then().statusCode(404);
	}

	@Test
	@DisplayName("POST /api/owners creates a new owner")
	void createOwner() {
		Map<String, String> body = Map.of("firstName", "Sam", "lastName", "Spade", "address", "1 Detective Way", "city",
				"San Francisco", "telephone", "1234567890");

		authenticated().body(body)
			.when()
			.post("/api/owners")
			.then()
			.statusCode(201)
			.body("id", notNullValue())
			.body("firstName", equalTo("Sam"))
			.body("lastName", equalTo("Spade"))
			.body("city", equalTo("San Francisco"));
	}

	@Test
	@DisplayName("PUT /api/owners/{id} updates an existing owner")
	void updateOwner() {
		Integer id = authenticated()
			.body(Map.of("firstName", "Update", "lastName", "Target", "address", "5 Old Rd", "city", "Oldtown",
					"telephone", "5550000000"))
			.when()
			.post("/api/owners")
			.then()
			.statusCode(201)
			.extract()
			.path("id");

		authenticated()
			.body(Map.of("firstName", "Update", "lastName", "Target", "address", "5 New Rd", "city", "Newtown",
					"telephone", "5551111111"))
			.when()
			.put("/api/owners/{id}", id)
			.then()
			.statusCode(200)
			.body("id", equalTo(id))
			.body("address", equalTo("5 New Rd"))
			.body("city", equalTo("Newtown"));
	}

	@Test
	@DisplayName("PUT /api/owners/{unknown} returns 404")
	void updateMissingOwnerReturns404() {
		authenticated().contentType(ContentType.JSON)
			.body(Map.of("firstName", "Ghost", "lastName", "Owner", "address", "nowhere", "city", "nowhere",
					"telephone", "0000000000"))
			.when()
			.put("/api/owners/{id}", 99999)
			.then()
			.statusCode(404);
	}

}
