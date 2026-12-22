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

import java.time.LocalDate;

/**
 * Request and response payloads for the boarding reservation API.
 */
public final class ReservationDtos {

	private ReservationDtos() {
	}

	/** Payload for creating a reservation (POST). */
	public record CreateReservationRequest(String petName, String ownerEmail, String promoCode, int roomNumber,
			int nights, int animalCount, int loyaltyPoints, PriceTier priceTier, double depositAmount,
			LocalDate checkInDate) {
	}

	/** Payload for updating a reservation (PUT): change nights and/or move status. */
	public record UpdateReservationRequest(Integer nights, ReservationStatus status) {
	}

	/** Response view of a reservation. */
	public record ReservationResponse(Integer id, String petName, String ownerEmail, int roomNumber, int nights,
			int animalCount, int loyaltyPoints, PriceTier priceTier, double depositAmount, LocalDate checkInDate,
			ReservationStatus status, boolean promoApplied) {

		public static ReservationResponse from(Reservation r) {
			boolean promoApplied = "WELCOME10".equals(r.getPromoCode());
			return new ReservationResponse(r.getId(), r.getPetName(), r.getOwnerEmail(), r.getRoomNumber(),
					r.getNights(), r.getAnimalCount(), r.getLoyaltyPoints(), r.getPriceTier(), r.getDepositAmount(),
					r.getCheckInDate(), r.getStatus(), promoApplied);
		}

	}

}
