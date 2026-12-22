package org.springframework.samples.petclinic.boarding;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.samples.petclinic.boarding.ReservationDtos.CreateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationDtos.UpdateReservationRequest;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationConflictException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationNotFoundException;
import org.springframework.samples.petclinic.boarding.ReservationExceptions.ReservationValidationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

	@Mock
	private ReservationRepository repository;

	@InjectMocks
	private ReservationService service;

	private CreateReservationRequest validRequest() {
		// BASIC, nights=3 → rate 50 → need deposit*1.1 >= 150 → 200 passes.
		return new CreateReservationRequest("Rex", "rex@example.com", "WELCOME10", 101, 3, 1, 0, PriceTier.BASIC, 200.0,
				LocalDate.now().plusDays(30));
	}

	@Test
	void createPersistsWhenAllConditionsPass() {
		when(repository.countByRoomNumberAndStatus(anyInt(), any())).thenReturn(0);
		when(repository.save(any(Reservation.class))).thenAnswer(inv -> {
			Reservation r = inv.getArgument(0);
			r.setId(42);
			return r;
		});

		Reservation saved = service.create(validRequest());

		assertThat(saved.getId()).isEqualTo(42);
		assertThat(saved.getStatus()).isEqualTo(ReservationStatus.PENDING);
		assertThat(saved.getCreatedAt()).isNotNull();
		// WELCOME10 grants +100 loyalty (solvable branch);
		// floorMod("WELCOME10".hashCode(),7)==4
		// so the +50 hash bonus does NOT apply here. 0 + 100 = 100.
		assertThat(saved.getLoyaltyPoints()).isEqualTo(100);
	}

	@Test
	void createRejectsNightsOutOfRange() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 0, 1, 0,
				PriceTier.BASIC, 200.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsInvalidEmail() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "not-an-email", null, 101, 3, 1, 0,
				PriceTier.BASIC, 200.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsVipWithoutEnoughLoyalty() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 3, 1, 100,
				PriceTier.VIP, 1000.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsWhenRoomAtCapacity() {
		when(repository.countByRoomNumberAndStatus(anyInt(), any())).thenReturn(2);
		assertThatThrownBy(() -> service.create(validRequest())).isInstanceOf(ReservationConflictException.class);
	}

	@Test
	void updateRejectsIllegalStatusTransition() {
		Reservation existing = existingReservation(ReservationStatus.CHECKED_IN, LocalDate.now().plusDays(10), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		UpdateReservationRequest req = new UpdateReservationRequest(null, ReservationStatus.PENDING);
		assertThatThrownBy(() -> service.update(7, req)).isInstanceOf(ReservationConflictException.class);
	}

	@Test
	void updateRejectsWhenStayAlreadyStarted() {
		Reservation existing = existingReservation(ReservationStatus.PENDING, LocalDate.now().minusDays(1), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		UpdateReservationRequest req = new UpdateReservationRequest(5, null);
		assertThatThrownBy(() -> service.update(7, req)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void getByIdThrowsWhenMissing() {
		when(repository.findById(999)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.getById(999, true)).isInstanceOf(ReservationNotFoundException.class);
	}

	@Test
	void deleteRejectsWhenStatusNotDeletable() {
		Reservation existing = existingReservation(ReservationStatus.CONFIRMED, LocalDate.now().plusDays(30), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		assertThatThrownBy(() -> service.delete(7)).isInstanceOf(ReservationConflictException.class);
	}

	@Test
	void createRejectsInsufficientDeposit() {
		// BASIC, nights=3 → required = 3*50 = 150; deposit 100 → 100*1.1 = 110 < 150.
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 3, 1, 0,
				PriceTier.BASIC, 100.0, LocalDate.now().plusDays(30));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void createRejectsPastCheckInDate() {
		CreateReservationRequest bad = new CreateReservationRequest("Rex", "rex@example.com", null, 101, 3, 1, 0,
				PriceTier.BASIC, 200.0, LocalDate.now().minusDays(1));
		assertThatThrownBy(() -> service.create(bad)).isInstanceOf(ReservationValidationException.class);
	}

	@Test
	void deleteRejectsWithin48HoursOfCheckIn() {
		Reservation existing = existingReservation(ReservationStatus.PENDING, LocalDate.now().plusDays(1), 3);
		when(repository.findById(7)).thenReturn(Optional.of(existing));
		assertThatThrownBy(() -> service.delete(7)).isInstanceOf(ReservationConflictException.class);
	}

	private Reservation existingReservation(ReservationStatus status, LocalDate checkIn, int nights) {
		Reservation r = new Reservation();
		r.setId(7);
		r.setPetName("Rex");
		r.setOwnerEmail("rex@example.com");
		r.setRoomNumber(101);
		r.setNights(nights);
		r.setAnimalCount(1);
		r.setLoyaltyPoints(0);
		r.setPriceTier(PriceTier.BASIC);
		r.setDepositAmount(200.0);
		r.setCheckInDate(checkIn);
		r.setStatus(status);
		r.setCreatedAt(LocalDateTime.now());
		return r;
	}

}
