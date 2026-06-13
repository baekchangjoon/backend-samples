package org.springframework.samples.petclinic.api;

import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Concurrency probes for the write endpoints.
 *
 * <p>
 * Unlike the other classes, these tests deliberately fire many requests <em>at the same
 * time</em> from a thread pool to provoke server-side race conditions — lost updates,
 * duplicate or missing rows, 500s under contention. Each test asserts the invariant that
 * should hold regardless of interleaving, so a violation is reported as a failure with
 * the actual numbers, making any concurrency defect in the server visible.
 */
class ConcurrencyBlackBoxIT extends ApiBlackBoxTestSupport {

	private static final int CONCURRENCY = 24;

	/**
	 * Runs {@code count} tasks concurrently and returns their results once all complete.
	 */
	private <T> List<T> runConcurrently(int count, Callable<T> task) throws InterruptedException {
		ExecutorService pool = Executors.newFixedThreadPool(CONCURRENCY);
		try {
			List<Callable<T>> tasks = IntStream.range(0, count)
				.<Callable<T>>mapToObj(i -> task)
				.collect(Collectors.toList());
			List<Future<T>> futures = pool.invokeAll(tasks);
			return futures.stream().map(f -> {
				try {
					return f.get();
				}
				catch (Exception ex) {
					throw new RuntimeException(ex);
				}
			}).collect(Collectors.toList());
		}
		finally {
			pool.shutdown();
			pool.awaitTermination(60, TimeUnit.SECONDS);
		}
	}

	@Test
	@DisplayName("Concurrent POST /api/owners all succeed with distinct ids")
	void concurrentOwnerCreatesAllSucceedWithDistinctIds() throws InterruptedException {
		int requests = 40;

		List<Integer> ids = runConcurrently(requests,
				() -> authenticated()
					.body(Map.of("firstName", "Race", "lastName", "Owner", "address", "1 Parallel Way", "city",
							"Threadville", "telephone", "5550001111"))
					.when()
					.post("/api/owners")
					.then()
					.statusCode(201)
					.extract()
					.path("id"));

		assertThat(ids).hasSize(requests).doesNotContainNull();
		assertThat(ids.stream().distinct().count()).as("every concurrently created owner must get a unique id")
			.isEqualTo(requests);
	}

	@Test
	@DisplayName("Concurrent POST /api/pets for the same owner persists every pet (no lost updates)")
	void concurrentPetCreatesForSameOwnerAreAllPersisted() throws InterruptedException {
		int ownerId = 6; // Jean Coleman
		int requests = 30;

		int before = petCount(ownerId);

		List<Integer> statuses = runConcurrently(requests,
				() -> authenticated().queryParam("ownerId", ownerId)
					.body(Map.of("name", "Stress", "birthDate", "2021-01-01", "type", Map.of("id", 1, "name", "cat")))
					.when()
					.post("/api/pets")
					.then()
					.extract()
					.statusCode());

		assertThat(statuses).as("no request should fail under contention").allMatch(code -> code == 201);

		int after = petCount(ownerId);
		assertThat(after - before).as("read-modify-write on the owner's pet collection must not lose writes")
			.isEqualTo(requests);
	}

	private int petCount(int ownerId) {
		return authenticated().when()
			.get("/api/owners/{id}", ownerId)
			.then()
			.statusCode(200)
			.extract()
			.path("pets.size()");
	}

}
