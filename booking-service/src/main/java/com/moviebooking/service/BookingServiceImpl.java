package com.moviebooking.service;

import com.moviebooking.dto.BookingRequest;
import com.moviebooking.dto.BookingResponse;
import com.moviebooking.dto.PaymentInitiationRequest;
import com.moviebooking.dto.ShowSeatAvailabilityResponse;
import com.moviebooking.entity.Seat;
import com.moviebooking.entity.Show;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.SeatRepository;
import com.moviebooking.service.helper.BookingHelperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingServiceImpl implements BookingService {

    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final RedisService redisService;
    private final KafkaProducerService kafkaProducerService;
    private final BookingHelperService bookingHelperService;

    // We can either fetch the data from the database using a non-clustered index or use Elasticsearch for data retrieval.
    @Override
    public ShowSeatAvailabilityResponse getSeatAvailability(Long showId) {
        log.info("Fetching seat availability for show: {}", showId);

        Show show = bookingHelperService.findActiveShow(showId);
        List<Seat> seats = seatRepository.findByShowId(showId);
        Map<String, String> seatStatusMap = bookingHelperService.buildSeatStatusMap(seats);

        return bookingHelperService.buildSeatAvailabilityResponse(show, seats, seatStatusMap);
    }

    @Override
    @Transactional
    public BookingResponse createBooking(BookingRequest request) {
        log.info("Creating booking for show: {}, seats: {}, user: {}",
                request.getShowId(), request.getSeatNumbers(), request.getUserId());

        var show = bookingHelperService.findActiveShow(request.getShowId());
        List<Seat> seats = seatRepository.findByShowIdAndSeatNumbers(request.getShowId(), request.getSeatNumbers());
        bookingHelperService.validateSeatsFound(seats, request.getSeatNumbers());

        List<Long> lockedSeatIds = new ArrayList<>();
        try {
            lockedSeatIds = bookingHelperService.acquireRedisLocks(seats);
            List<Seat> availableSeats = bookingHelperService.lockSeatsInDatabase(request.getShowId(), request.getSeatNumbers());
            bookingHelperService.markSeatsAsLocked(availableSeats);
            var savedBooking = bookingHelperService.createAndSaveBooking(request, show, availableSeats);
            log.info("Booking created successfully: {}", savedBooking.getBookingReference());
            return bookingHelperService.buildBookingResponse(savedBooking);
        } catch (Exception e) {
            redisService.releaseLocks(lockedSeatIds);
            throw e;
        }
    }

    @Override
    public String initiatePayment(PaymentInitiationRequest request) {
        log.info("Initializing payment for booking: {}", request.getBookingId());

        var booking = bookingRepository.findById(request.getBookingId())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + request.getBookingId()));
        bookingHelperService.validateBookingIsPending(booking);
        
        // Set booking amount in payment request
        request.setAmount(booking.getTotalAmount());
        kafkaProducerService.publishPaymentRequest(request);

        return "Payment initialization request published for booking: " + request.getBookingId();
    }
}
