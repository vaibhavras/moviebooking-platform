package com.moviebooking.service;

import com.moviebooking.dto.PaymentInitiationRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaProducerService {

    private final KafkaTemplate<String, PaymentInitiationRequest> kafkaTemplate;
    private static final String PAYMENT_TOPIC = "payment-initiation";

    public void publishPaymentRequest(PaymentInitiationRequest request) {
        log.info("Publishing payment request to Kafka for booking: {}", request.getBookingId());
        kafkaTemplate.send(PAYMENT_TOPIC, request);
        log.info("Payment request published successfully for booking: {}", request.getBookingId());
    }
}
