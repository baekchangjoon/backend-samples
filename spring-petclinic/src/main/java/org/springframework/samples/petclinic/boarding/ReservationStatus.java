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
 * Lifecycle status of a boarding reservation, with the legal-transition rule expressed as
 * pure enum logic (Z3-solvable).
 */
public enum ReservationStatus {

	PENDING, CONFIRMED, CHECKED_IN, CANCELLED;

	/**
	 * Whether a reservation may move from this status to {@code target}.
	 */
	public boolean canTransitionTo(ReservationStatus target) {
		return switch (this) {
			case PENDING -> target == CONFIRMED || target == CANCELLED;
			case CONFIRMED -> target == CHECKED_IN || target == CANCELLED;
			case CHECKED_IN, CANCELLED -> false;
		};
	}

}
