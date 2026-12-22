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
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

import org.springframework.samples.petclinic.boarding.ReservationDtos.CreateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationDtos.UpdateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationConflictException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationNotFoundException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationValidationException;
import org.springframework.stereotype.Service;

/**
 * Domain logic for boarding reservations. Deliberately holds a dense mix of
 * parameter-only conditionals (range/equality/length/enum) and environment-dependent ones
 * (DB state, current time, regex, hashing, non-linear arithmetic).
 */
@Service
public class ReservationService {

	private static final int ROOM_CAPACITY = 2;

	private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+\\.[\\w.]+$");

	private final ReservationRepository repository;

	public ReservationService(ReservationRepository repository) {
		this.repository = repository;
	}

	public Reservation create(CreateReservationRequest req) {
		if (req.nights() < 1 || req.nights() > 30) {
			throw new ReservationValidationException("nights must be between 1 and 30");
		}
		if (req.roomNumber() < 100 || req.roomNumber() > 499) {
			throw new ReservationValidationException("roomNumber must be between 100 and 499");
		}
		if (req.animalCount() < 1 || req.animalCount() > 4) {
			throw new ReservationValidationException("animalCount must be between 1 and 4");
		}
		if (req.petName() == null || req.petName().length() < 2 || req.petName().length() > 50) {
			throw new ReservationValidationException("petName length must be between 2 and 50");
		}
		if (req.priceTier() == null) {
			throw new ReservationValidationException("priceTier is required");
		}
		if (req.priceTier() == PriceTier.VIP && req.loyaltyPoints() < 500) {
			throw new ReservationValidationException("VIP requires at least 500 loyalty points");
		}
		if (req.ownerEmail() == null || !EMAIL.matcher(req.ownerEmail()).matches()) {
			throw new ReservationValidationException("ownerEmail is not a valid email");
		}
		if (req.checkInDate() == null || !req.checkInDate().isAfter(LocalDate.now())) {
			throw new ReservationValidationException("checkInDate must be in the future");
		}
		if (req.depositAmount() * 1.1 < req.nights() * req.priceTier().getNightlyRate()) {
			throw new ReservationValidationException("depositAmount is insufficient for the stay");
		}
		if (repository.countByRoomNumberAndStatus(req.roomNumber(), ReservationStatus.CONFIRMED) >= ROOM_CAPACITY) {
			throw new ReservationConflictException("room is at confirmed capacity");
		}

		int loyalty = req.loyaltyPoints();
		if ("WELCOME10".equals(req.promoCode())) {
			loyalty += 100;
		}
		if (req.promoCode() != null && Math.floorMod(req.promoCode().hashCode(), 7) == 3) {
			loyalty += 50;
		}

		Reservation r = new Reservation();
		r.setPetName(req.petName());
		r.setOwnerEmail(req.ownerEmail());
		r.setPromoCode(req.promoCode());
		r.setRoomNumber(req.roomNumber());
		r.setNights(req.nights());
		r.setAnimalCount(req.animalCount());
		r.setLoyaltyPoints(loyalty);
		r.setPriceTier(req.priceTier());
		r.setDepositAmount(req.depositAmount());
		r.setCheckInDate(req.checkInDate());
		r.setStatus(ReservationStatus.PENDING);
		r.setCreatedAt(LocalDateTime.now());
		return repository.save(r);
	}

	public Reservation getById(int id, boolean includeStale) {
		Reservation r = repository.findById(id)
			.orElseThrow(() -> new ReservationNotFoundException("reservation " + id + " not found"));
		if (!includeStale && r.getCheckInDate().isBefore(LocalDate.now())) {
			throw new ReservationNotFoundException("reservation " + id + " is stale");
		}
		return r;
	}

	public List<Reservation> list(Integer minNights, PriceTier tier, boolean recentOnly) {
		LocalDateTime cutoff = LocalDateTime.now().minusDays(7);
		return repository.findAll().stream().filter(r -> minNights == null || r.getNights() >= minNights).filter(r -> {
			return tier == null || r.getPriceTier() == tier;
		}).filter(r -> !recentOnly || r.getCreatedAt().isAfter(cutoff)).toList();
	}

	public Reservation update(int id, UpdateReservationRequest req) {
		Reservation existing = repository.findById(id)
			.orElseThrow(() -> new ReservationNotFoundException("reservation " + id + " not found"));

		if (!LocalDate.now().isBefore(existing.getCheckInDate())) {
			throw new ReservationValidationException("stay has already started; cannot edit");
		}

		if (req.status() != null && req.status() != existing.getStatus()
				&& !existing.getStatus().canTransitionTo(req.status())) {
			throw new ReservationConflictException(
					"illegal transition " + existing.getStatus() + " -> " + req.status());
		}

		if (req.nights() != null) {
			if (req.nights() < 1 || req.nights() > 30) {
				throw new ReservationValidationException("nights must be between 1 and 30");
			}
			if (req.nights() != existing.getNights() && repository.countByRoomNumberAndStatus(existing.getRoomNumber(),
					ReservationStatus.CONFIRMED) >= ROOM_CAPACITY) {
				throw new ReservationConflictException("room is at confirmed capacity for the changed stay");
			}
			existing.setNights(req.nights());
		}

		if (req.status() != null) {
			existing.setStatus(req.status());
		}
		return repository.save(existing);
	}

	public void delete(int id) {
		Reservation existing = repository.findById(id)
			.orElseThrow(() -> new ReservationNotFoundException("reservation " + id + " not found"));

		if (existing.getStatus() != ReservationStatus.PENDING && existing.getStatus() != ReservationStatus.CANCELLED) {
			throw new ReservationConflictException("only PENDING or CANCELLED reservations can be deleted");
		}
		LocalDateTime checkIn = existing.getCheckInDate().atStartOfDay();
		if (checkIn.isBefore(LocalDateTime.now().plusHours(48))) {
			throw new ReservationConflictException("cannot delete within 48 hours of check-in");
		}
		repository.delete(existing);
	}

}
