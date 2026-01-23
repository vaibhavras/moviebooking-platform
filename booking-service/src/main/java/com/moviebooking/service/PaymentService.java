package com.moviebooking.service;

import java.math.BigDecimal;

/**
 * Interface for payment service operations
 */
public interface PaymentService {
    
    /**
     * Process payment through payment gateway
     * @param amount Amount to charge
     * @param paymentMethod Payment method (CREDIT_CARD, DEBIT_CARD, UPI, etc.)
     * @return Transaction ID from payment gateway
     */
    String processPayment(BigDecimal amount, String paymentMethod);
}
