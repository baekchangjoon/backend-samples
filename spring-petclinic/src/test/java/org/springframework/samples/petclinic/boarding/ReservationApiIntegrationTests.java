package org.springframework.samples.petclinic.boarding;

import java.time.LocalDate;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
class ReservationApiIntegrationTests {

	@Value("${local.server.port}")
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
		assertThat(resp.getStatusCode().value()).isEqualTo(422);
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
