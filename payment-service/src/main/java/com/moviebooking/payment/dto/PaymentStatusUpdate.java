package com.moviebooking.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentStatusUpdate {
    private Long bookingId;
    private String transactionId;
    private String paymentStatus; // SUCCESS, FAILED
}
