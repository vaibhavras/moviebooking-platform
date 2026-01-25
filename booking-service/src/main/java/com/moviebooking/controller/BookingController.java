package com.moviebooking.controller;

import com.moviebooking.dto.BookingRequest;
import com.moviebooking.dto.BookingResponse;
import com.moviebooking.dto.PaymentInitiationRequest;
import com.moviebooking.dto.ShowSeatAvailabilityResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Interface for booking management REST API endpoints with documentation.
 */
@Tag(name = "Booking Management", description = "APIs for managing movie ticket bookings")
@RequestMapping("/api/v1/bookings")
public interface BookingController {
    
    /**
     * Get seat availability for a show
     * 
     * @param showId The ID of the show
     * @return ShowSeatAvailabilityResponse containing seat availability information
     */
    @Operation(
        summary = "Get seat availability",
        description = "Retrieves the current seat status and layout for a given show ID. " +
                     "Returns available, booked, and locked seat counts along with seat layout."
    )
    @GetMapping("/availability")
    ResponseEntity<ShowSeatAvailabilityResponse> getSeatAvailability(@RequestParam("showId") Long showId);
    
    /**
     * Create a new booking
     * 
     * @param request Booking request containing show ID, seat numbers, and user ID
     * @return BookingResponse with booking details including booking reference
     */
    @Operation(
        summary = "Create booking",
        description = "Creates a new booking and locks the requested seats. " +
                     "The booking will be in PENDING status until payment is confirmed. " +
                     "Seats are locked for 10 minutes to complete the booking process."
    )
    @PostMapping
    ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request);
    
    /**
     * Initialize payment - publishes payment details to Kafka
     * 
     * @param request Payment initiation request containing booking ID, payment method and token
     * @return String message confirming payment initiation
     */
    @Operation(
        summary = "Initialize payment",
        description = "Publishes payment details to Kafka for processing. " +
                     "Payment service will process and send status update back via Kafka."
    )
    @PostMapping("/payment/initiate")
    ResponseEntity<String> initiatePayment(@Valid @RequestBody PaymentInitiationRequest request);
}
