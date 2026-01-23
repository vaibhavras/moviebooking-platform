package com.moviebooking.payment.service;

import com.moviebooking.payment.dto.PaymentInitiationRequest;
import com.moviebooking.payment.dto.PaymentStatusUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Payment Processor Service
 * Consumes payment initiation requests from Kafka and processes payments
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentProcessorService {

    private final KafkaProducerService kafkaProducerService;

    @KafkaListener(topics = "payment-initiation", groupId = "payment-service")
    public void processPayment(PaymentInitiationRequest request) {
        log.info("Processing payment for booking: {}", request.getBookingId());

        try {
            // TODO: Integrate with actual payment gateway (Stripe, Razorpay, PayPal, etc.)
            // Example: PaymentResult result = stripeGateway.charge(request.getAmount(), request.getPaymentToken());
            
            // TODO: Save payment information to payment service's own database for analytics
            // This will help in payment analytics, refund tracking, reconciliation, etc.
            // Example: paymentRepository.save(Payment.builder()...build());
            
            // Mock payment processing
            String transactionId = "TXN_" + UUID.randomUUID();
            String paymentStatus = "SUCCESS"; // In production, use result from payment gateway

            PaymentStatusUpdate statusUpdate = PaymentStatusUpdate.builder()
                    .bookingId(request.getBookingId())
                    .transactionId(transactionId)
                    .paymentStatus(paymentStatus)
                    .build();

            kafkaProducerService.publishPaymentStatus(statusUpdate);
            
        } catch (Exception e) {
            log.error("Payment processing failed for booking: {}", request.getBookingId(), e);
            PaymentStatusUpdate statusUpdate = PaymentStatusUpdate.builder()
                    .bookingId(request.getBookingId())
                    .paymentStatus("FAILED")
                    .build();
            kafkaProducerService.publishPaymentStatus(statusUpdate);
        }
    }
}
