package com.moviebooking.enums;

public enum BookingStatus {
    PENDING,        // Seats locked, payment pending
    CONFIRMED,      // Payment successful, booking confirmed
    CANCELLED,      // User cancelled
    FAILED          // Payment failed
}
