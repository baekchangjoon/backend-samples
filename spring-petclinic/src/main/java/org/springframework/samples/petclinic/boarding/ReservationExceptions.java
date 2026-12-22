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

/**
 * Domain exceptions for the boarding reservation API, mapped to HTTP statuses by
 * {@link ReservationRestController}'s exception handler.
 */
public final class ReservationExceptions {

	private ReservationExceptions() {
	}

	/** Domain validation failure → HTTP 422. */
	public static class ReservationValidationException extends RuntimeException {

		public ReservationValidationException(String message) {
			super(message);
		}

	}

	/** State/capacity conflict → HTTP 409. */
	public static class ReservationConflictException extends RuntimeException {

		public ReservationConflictException(String message) {
			super(message);
		}

	}

	/** Reservation not found → HTTP 404. */
	public static class ReservationNotFoundException extends RuntimeException {

		public ReservationNotFoundException(String message) {
			super(message);
		}

	}

	/** Malformed request (shape/guard failure) → HTTP 400. */
	public static class ReservationBadRequestException extends RuntimeException {

		public ReservationBadRequestException(String message) {
			super(message);
		}

	}

}
