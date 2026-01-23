package com.moviebooking.service;

import com.moviebooking.dto.PaymentStatusUpdate;
import com.moviebooking.entity.Booking;
import com.moviebooking.entity.BookingSeat;
import com.moviebooking.entity.Seat;
import com.moviebooking.enums.BookingStatus;
import com.moviebooking.enums.SeatStatus;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.SeatRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class KafkaConsumerService {

    private final BookingRepository bookingRepository;
    private final SeatRepository seatRepository;
    private final RedisService redisService;

    @KafkaListener(topics = "payment-status", groupId = "booking-service", concurrency = "3")
    @Transactional
    public void handlePaymentStatusUpdate(PaymentStatusUpdate paymentStatus) {
        log.info("Received payment status update: {}", paymentStatus);

        Booking booking = bookingRepository.findById(paymentStatus.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + paymentStatus.getBookingId()));

        if ("SUCCESS".equals(paymentStatus.getPaymentStatus())) {
            booking.setStatus(BookingStatus.CONFIRMED);
            booking.setPaymentTransactionId(paymentStatus.getTransactionId());
            bookingRepository.save(booking);

            // Mark seats as booked
            List<Seat> seats = booking.getBookingSeats().stream()
                    .map(BookingSeat::getSeat).collect(Collectors.toList());
            seats.forEach(seat -> seat.setStatus(SeatStatus.BOOKED));
            seatRepository.saveAll(seats);

            // Release Redis locks
            List<Long> seatIds = seats.stream().map(Seat::getId).collect(Collectors.toList());
            redisService.releaseLocksForBooking(seatIds);

            log.info("Booking confirmed successfully: {}", booking.getBookingReference());
        } else {
            booking.setStatus(BookingStatus.CANCELLED);
            bookingRepository.save(booking);

            // Release seats and Redis locks
            List<Seat> seats = booking.getBookingSeats().stream()
                    .map(bs -> bs.getSeat())
                    .collect(Collectors.toList());
            seats.forEach(seat -> seat.setStatus(SeatStatus.AVAILABLE));
            seatRepository.saveAll(seats);

            List<Long> seatIds = seats.stream().map(Seat::getId).collect(Collectors.toList());
            redisService.releaseLocksForBooking(seatIds);

            log.info("Booking cancelled due to payment failure: {}", booking.getBookingReference());
        }
    }
}
