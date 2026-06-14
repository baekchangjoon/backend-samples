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

import org.springframework.samples.petclinic.model.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * A pet boarding reservation. Standalone (no FK to Owner/Pet); its fields are chosen to
 * support a wide range of conditional checks in {@link ReservationService}.
 */
@Entity
@Table(name = "reservations")
public class Reservation extends BaseEntity {

	@Column(name = "pet_name")
	private String petName;

	@Column(name = "owner_email")
	private String ownerEmail;

	@Column(name = "promo_code")
	private String promoCode;

	@Column(name = "room_number")
	private int roomNumber;

	@Column(name = "nights")
	private int nights;

	@Column(name = "animal_count")
	private int animalCount;

	@Column(name = "loyalty_points")
	private int loyaltyPoints;

	@Column(name = "price_tier")
	@Enumerated(EnumType.STRING)
	private PriceTier priceTier;

	@Column(name = "deposit_amount")
	private double depositAmount;

	@Column(name = "check_in_date")
	private LocalDate checkInDate;

	@Column(name = "status")
	@Enumerated(EnumType.STRING)
	private ReservationStatus status;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	public String getPetName() {
		return this.petName;
	}

	public void setPetName(String petName) {
		this.petName = petName;
	}

	public String getOwnerEmail() {
		return this.ownerEmail;
	}

	public void setOwnerEmail(String ownerEmail) {
		this.ownerEmail = ownerEmail;
	}

	public String getPromoCode() {
		return this.promoCode;
	}

	public void setPromoCode(String promoCode) {
		this.promoCode = promoCode;
	}

	public int getRoomNumber() {
		return this.roomNumber;
	}

	public void setRoomNumber(int roomNumber) {
		this.roomNumber = roomNumber;
	}

	public int getNights() {
		return this.nights;
	}

	public void setNights(int nights) {
		this.nights = nights;
	}

	public int getAnimalCount() {
		return this.animalCount;
	}

	public void setAnimalCount(int animalCount) {
		this.animalCount = animalCount;
	}

	public int getLoyaltyPoints() {
		return this.loyaltyPoints;
	}

	public void setLoyaltyPoints(int loyaltyPoints) {
		this.loyaltyPoints = loyaltyPoints;
	}

	public PriceTier getPriceTier() {
		return this.priceTier;
	}

	public void setPriceTier(PriceTier priceTier) {
		this.priceTier = priceTier;
	}

	public double getDepositAmount() {
		return this.depositAmount;
	}

	public void setDepositAmount(double depositAmount) {
		this.depositAmount = depositAmount;
	}

	public LocalDate getCheckInDate() {
		return this.checkInDate;
	}

	public void setCheckInDate(LocalDate checkInDate) {
		this.checkInDate = checkInDate;
	}

	public ReservationStatus getStatus() {
		return this.status;
	}

	public void setStatus(ReservationStatus status) {
		this.status = status;
	}

	public LocalDateTime getCreatedAt() {
		return this.createdAt;
	}

	public void setCreatedAt(LocalDateTime createdAt) {
		this.createdAt = createdAt;
	}

}
