package com.moviebooking.service;

import com.moviebooking.dto.BookingRequest;
import com.moviebooking.dto.BookingResponse;
import com.moviebooking.dto.PaymentInitiationRequest;
import com.moviebooking.dto.ShowSeatAvailabilityResponse;

/**
 * Interface for booking service operations
 */
public interface BookingService {
    
    /**
     * Get seat availability for a show
     * @param showId The ID of the show
     * @return ShowSeatAvailabilityResponse containing seat availability information
     */
    ShowSeatAvailabilityResponse getSeatAvailability(Long showId);
    
    /**
     * Create a booking - locks seats and creates pending booking
     * @param request Booking request containing show ID, seat numbers, and user ID
     * @return BookingResponse with booking details
     */
    BookingResponse createBooking(BookingRequest request);
    
    /**
     * Initialize payment - publishes payment details to Kafka
     * @param request Payment initiation request
     * @return String message confirming payment initiation
     */
    String initiatePayment(PaymentInitiationRequest request);
}
