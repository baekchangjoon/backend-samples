package org.springframework.samples.petclinic.api;

import java.util.Date;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.anyOf;
import static org.hamcrest.Matchers.is;

/**
 * Black-box tests that probe how the server rejects bad bearer tokens.
 *
 * <p>
 * These mirror the positive-path coverage in {@link OwnerApiBlackBoxIT} from the opposite
 * direction: a protected endpoint ({@code GET /api/owners}) must refuse every token that
 * is tampered with, forged with the wrong signing key, structurally broken, or presented
 * without the {@code Bearer} scheme. Everything is exercised purely over HTTP, exactly as
 * an external attacker would — the suite never learns the server's real
 * {@code jwt.secret}, so a forged token can only be signed with a <em>different</em> key,
 * which is precisely why the server must reject it.
 *
 * <p>
 * A genuinely-expired-but-correctly-signed token is intentionally not covered here:
 * forging one requires the server's secret, which a black-box client does not (and should
 * not) have. That path belongs to an in-process unit test of {@code JwtUtil} instead.
 */
class TokenRejectionBlackBoxIT extends ApiBlackBoxTestSupport {

	private static final String PROTECTED_ENDPOINT = "/api/owners";

	/** Any HS256 key unrelated to the server's real secret; long enough for HS256. */
	private static final SecretKey FOREIGN_KEY = Keys
		.hmacShaKeyFor("a-completely-unrelated-signing-secret-of-sufficient-length".getBytes());

	private static void assertRejected(io.restassured.specification.RequestSpecification request) {
		request.when().get(PROTECTED_ENDPOINT).then().statusCode(anyOf(is(401), is(403)));
	}

	@Test
	@DisplayName("A token with a tampered signature is rejected")
	void tamperedSignatureTokenIsRejected() {
		String[] parts = authToken().split("\\.");
		char[] signature = parts[2].toCharArray();
		int middle = signature.length / 2;
		signature[middle] = (signature[middle] == 'A') ? 'B' : 'A';
		String tampered = parts[0] + "." + parts[1] + "." + new String(signature);

		assertRejected(given().header("Authorization", "Bearer " + tampered));
	}

	@Test
	@DisplayName("A token signed with the wrong secret is rejected even with a valid 'admin' subject")
	void tokenSignedWithWrongSecretIsRejected() {
		long now = System.currentTimeMillis();
		String forged = Jwts.builder()
			.subject(USERNAME)
			.issuedAt(new Date(now))
			.expiration(new Date(now + 3_600_000))
			.signWith(FOREIGN_KEY, SignatureAlgorithm.HS256)
			.compact();

		assertRejected(given().header("Authorization", "Bearer " + forged));
	}

	@Test
	@DisplayName("A garbage token is rejected")
	void garbageTokenIsRejected() {
		assertRejected(given().header("Authorization", "Bearer not-a-real-token"));
	}

	@Test
	@DisplayName("A structurally malformed token is rejected")
	void malformedTokenStructureIsRejected() {
		assertRejected(given().header("Authorization", "Bearer aaa.bbb"));
	}

	@Test
	@DisplayName("A token presented without the 'Bearer' scheme is rejected")
	void tokenWithoutBearerSchemeIsRejected() {
		assertRejected(given().header("Authorization", authToken()));
	}

}
