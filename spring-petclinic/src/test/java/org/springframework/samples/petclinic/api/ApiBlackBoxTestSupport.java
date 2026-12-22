package org.springframework.samples.petclinic.api;

import java.util.Map;

import io.restassured.RestAssured;
import io.restassured.config.HttpClientConfig;
import io.restassured.config.RestAssuredConfig;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import org.apache.http.impl.client.DefaultHttpClient;
import org.apache.http.impl.conn.PoolingClientConnectionManager;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.extension.ExtendWith;

import static io.restassured.RestAssured.given;

/**
 * Base class for out-of-process, black-box API tests driven by REST Assured.
 *
 * <p>
 * These tests do <strong>not</strong> boot the Spring application context. They talk to a
 * separately running PetClinic instance purely over HTTP, exactly as an external client
 * would. Point them at a target with the {@code petclinic.base-url} system property (or
 * the {@code PETCLINIC_BASE_URL} environment variable); both default to
 * {@code http://localhost:8080}.
 *
 * <p>
 * They are tagged {@code blackbox} so the regular unit-test run ignores them. The suite
 * is configured to run <strong>in parallel</strong> (concurrent classes and methods) so
 * that any concurrency problems in the server surface as failures. Because of that,
 * everything in this base class is thread-safe: the base URI is fixed once during class
 * initialization and never mutated afterwards, and the shared bearer token is obtained
 * exactly once behind a lock. Any failure therefore points at the server under test, not
 * at the harness.
 *
 * <pre>
 * # Maven
 * ./mvnw test -Pblackbox -Dpetclinic.base-url=http://localhost:8080
 *
 * # Gradle
 * ./gradlew blackboxTest -Dpetclinic.base-url=http://localhost:8080
 * </pre>
 */
@Tag("blackbox")
@ExtendWith(PerTestCoverageExtension.class)
abstract class ApiBlackBoxTestSupport {

	protected static final String DEFAULT_BASE_URL = "http://localhost:8080";

	/** Credentials hard-coded in {@code CustomUserDetailsService}. */
	protected static final String USERNAME = "admin";

	protected static final String PASSWORD = "password";

	/** Bearer token shared by every test; obtained once, lazily and thread-safely. */
	private static volatile String cachedToken;

	static {
		// Set once during class initialization (happens-before every test), then only
		// read,
		// so concurrent requests never mutate REST Assured's global state.
		RestAssured.baseURI = resolveBaseUrl();
		RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
		// By default REST Assured opens a fresh, unpooled socket per request. Under the
		// parallel run that storms the server's accept backlog ("connection refused")
		// before
		// any request is processed, masking the application behaviour we want to probe.
		// Reuse
		// a single bounded, keep-alive connection pool so requests actually reach the
		// server
		// and genuine server-side races become the signal.
		RestAssured.config = RestAssuredConfig.config()
			.httpClient(HttpClientConfig.httpClientConfig().httpClientFactory(() -> {
				PoolingClientConnectionManager cm = new PoolingClientConnectionManager();
				cm.setMaxTotal(64);
				cm.setDefaultMaxPerRoute(64);
				return new DefaultHttpClient(cm);
			}).reuseHttpClientInstance());
	}

	private static String resolveBaseUrl() {
		String fromProperty = System.getProperty("petclinic.base-url");
		if (fromProperty != null && !fromProperty.isBlank()) {
			return fromProperty;
		}
		String fromEnv = System.getenv("PETCLINIC_BASE_URL");
		if (fromEnv != null && !fromEnv.isBlank()) {
			return fromEnv;
		}
		return DEFAULT_BASE_URL;
	}

	/**
	 * Authenticates against {@code POST /api/auth/login} and returns the raw JWT.
	 */
	protected static String login(String username, String password) {
		return given().contentType(ContentType.JSON)
			.body(Map.of("username", username, "password", password))
			.when()
			.post("/api/auth/login")
			.then()
			.statusCode(200)
			.extract()
			.path("token");
	}

	/**
	 * The shared bearer token, logged in once regardless of how many threads ask for it.
	 */
	protected static String authToken() {
		String token = cachedToken;
		if (token == null) {
			synchronized (ApiBlackBoxTestSupport.class) {
				token = cachedToken;
				if (token == null) {
					token = cachedToken = login(USERNAME, PASSWORD);
				}
			}
		}
		return token;
	}

	/**
	 * A request specification carrying the shared bearer token and a JSON content type.
	 */
	protected RequestSpecification authenticated() {
		return given().header("Authorization", "Bearer " + authToken()).contentType(ContentType.JSON);
	}

}
