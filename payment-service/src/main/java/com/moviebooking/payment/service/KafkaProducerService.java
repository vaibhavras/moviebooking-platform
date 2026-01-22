package com.moviebooking.payment.service;

import com.moviebooking.payment.dto.PaymentStatusUpdate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, PaymentStatusUpdate> kafkaTemplate;
    private static final String PAYMENT_STATUS_TOPIC = "payment-status";

    public void publishPaymentStatus(PaymentStatusUpdate statusUpdate) {
        log.info("Publishing payment status to Kafka for booking: {}", statusUpdate.getBookingId());
        kafkaTemplate.send(PAYMENT_STATUS_TOPIC, statusUpdate);
        log.info("Payment status published successfully: bookingId={}, status={}", 
                statusUpdate.getBookingId(), statusUpdate.getPaymentStatus());
    }
}
