package org.springframework.samples.petclinic.api;

import java.util.Map;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

/**
 * Black-box tests for the authentication API ({@code /api/auth}).
 */
class AuthApiBlackBoxIT extends ApiBlackBoxTestSupport {

	@Test
	@DisplayName("POST /api/auth/login with valid credentials returns a JWT")
	void loginWithValidCredentialsReturnsToken() {
		given().contentType(ContentType.JSON)
			.body(Map.of("username", USERNAME, "password", PASSWORD))
			.when()
			.post("/api/auth/login")
			.then()
			.statusCode(200)
			.body("token", notNullValue())
			.body("type", equalTo("Bearer"))
			.body("username", equalTo(USERNAME))
			.body("expiresIn", equalTo(86400));
	}

	@Test
	@DisplayName("POST /api/auth/login with bad credentials returns 400")
	void loginWithInvalidCredentialsReturns400() {
		given().contentType(ContentType.JSON)
			.body(Map.of("username", USERNAME, "password", "wrong-password"))
			.when()
			.post("/api/auth/login")
			.then()
			.statusCode(400)
			.body("error", notNullValue());
	}

	@Test
	@DisplayName("POST /api/auth/validate with a valid token reports the token as valid")
	void validateValidTokenReturnsValidTrue() {
		given().header("Authorization", "Bearer " + authToken())
			.when()
			.post("/api/auth/validate")
			.then()
			.statusCode(200)
			.body("valid", is(true))
			.body("username", equalTo(USERNAME));
	}

	@Test
	@DisplayName("POST /api/auth/validate with a bogus token reports the token as invalid")
	void validateInvalidTokenReturnsValidFalse() {
		given().header("Authorization", "Bearer not-a-real-token")
			.when()
			.post("/api/auth/validate")
			.then()
			.statusCode(200)
			.body("valid", is(false));
	}

}
