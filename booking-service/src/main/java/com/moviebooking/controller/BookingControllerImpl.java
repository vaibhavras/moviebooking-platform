package com.moviebooking.controller;

import com.moviebooking.dto.BookingRequest;
import com.moviebooking.dto.BookingResponse;
import com.moviebooking.dto.PaymentInitiationRequest;
import com.moviebooking.dto.ShowSeatAvailabilityResponse;
import com.moviebooking.service.BookingService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/bookings")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Booking Management", description = "APIs for managing movie ticket bookings")
public class BookingControllerImpl implements BookingController {

    private final BookingService bookingService;

    @Override
    public ResponseEntity<ShowSeatAvailabilityResponse> getSeatAvailability(@RequestParam Long showId) {
        log.info("Request to get seat availability for show: {}", showId);
        return ResponseEntity.ok(bookingService.getSeatAvailability(showId));
    }

    @Override
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request) {
        log.info("Request to create booking: {}", request);
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(request));
    }

    @Override
    public ResponseEntity<String> initiatePayment(@Valid @RequestBody PaymentInitiationRequest request) {
        log.info("Request to initialize payment for booking: {}", request.getBookingId());
        return ResponseEntity.ok(bookingService.initiatePayment(request));
    }
}
