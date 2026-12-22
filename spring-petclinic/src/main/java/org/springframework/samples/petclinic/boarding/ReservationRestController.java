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
