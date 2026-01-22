package com.moviebooking.service.helper;

import com.moviebooking.dto.BookingRequest;
import com.moviebooking.dto.BookingResponse;
import com.moviebooking.dto.ShowSeatAvailabilityResponse;
import com.moviebooking.entity.*;
import com.moviebooking.enums.BookingStatus;
import com.moviebooking.enums.SeatStatus;
import com.moviebooking.exception.BookingException;
import com.moviebooking.exception.ResourceNotFoundException;
import com.moviebooking.repository.BookingRepository;
import com.moviebooking.repository.SeatRepository;
import com.moviebooking.repository.ShowRepository;
import com.moviebooking.service.RedisService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookingHelperService {

    private final ShowRepository showRepository;
    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;
    private final RedisService redisService;
    private final ModelMapper modelMapper;

    public Show findActiveShow(Long showId) {
        return showRepository.findByIdAndIsActiveTrue(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found with id: " + showId));
    }

    public void validateSeatsFound(List<Seat> seats, List<String> requestedSeatNumbers) {
        if (seats.size() != requestedSeatNumbers.size()) {
            throw new BookingException("One or more seats not found");
        }
    }

    public List<Long> acquireRedisLocks(List<Seat> seats) {
        List<Long> lockedSeatIds = new ArrayList<>();
        for (Seat seat : seats) {
            if (!redisService.acquireLock(seat.getId())) {
                redisService.releaseLocks(lockedSeatIds);
                throw new BookingException("Seat " + seat.getSeatNumber() + " is currently being booked by another user");
            }
            lockedSeatIds.add(seat.getId());
        }
        return lockedSeatIds;
    }

    public List<Seat> lockSeatsInDatabase(Long showId, List<String> seatNumbers) {
        List<Seat> availableSeats = seatRepository.findAndLockAvailableSeats(
                showId, seatNumbers, SeatStatus.AVAILABLE);
        if (availableSeats.size() != seatNumbers.size()) {
            throw new BookingException("One or more seats are not available");
        }
        return availableSeats;
    }

    public void markSeatsAsLocked(List<Seat> seats) {
        seats.forEach(seat -> seat.setStatus(SeatStatus.LOCKED));
        seatRepository.saveAll(seats);
    }

    public Booking createAndSaveBooking(BookingRequest request, Show show, List<Seat> seats) {
        BigDecimal totalAmount = calculateTotalAmount(show, seats.size());
        String bookingReference = generateBookingReference();
        Booking booking = buildBooking(request, show, totalAmount, bookingReference);
        Booking savedBooking = bookingRepository.save(booking);
        associateSeatsWithBooking(savedBooking, seats);
        return bookingRepository.save(savedBooking);
    }

    public BigDecimal calculateTotalAmount(Show show, int seatCount) {
        return show.getTicketPrice().multiply(BigDecimal.valueOf(seatCount));
    }

    public String generateBookingReference() {
        return "BK" + UUID.randomUUID();
    }

    public Booking buildBooking(BookingRequest request, Show show, BigDecimal totalAmount, String bookingReference) {
        return Booking.builder()
                .bookingReference(bookingReference)
                .userId(request.getUserId())
                .show(show)
                .totalAmount(totalAmount)
                .status(BookingStatus.PENDING)
                .build();
    }

    public void associateSeatsWithBooking(Booking booking, List<Seat> seats) {
        List<BookingSeat> bookingSeats = seats.stream()
                .map(seat -> BookingSeat.builder().booking(booking).seat(seat).build())
                .collect(Collectors.toList());
        booking.setBookingSeats(bookingSeats);
    }

    public void validateBookingIsPending(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) {
            throw new BookingException("Booking is not in PENDING status. Current status: " + booking.getStatus());
        }
    }

    public Map<String, String> buildSeatStatusMap(List<Seat> seats) {
        return seats.stream()
                .collect(Collectors.toMap(Seat::getSeatNumber, seat -> seat.getStatus().name()));
    }

    public ShowSeatAvailabilityResponse buildSeatAvailabilityResponse(Show show, List<Seat> seats, Map<String, String> seatStatusMap) {
        return ShowSeatAvailabilityResponse.builder()
                .showId(show.getId())
                .movieId(show.getMovie().getId())
                .movieTitle(show.getMovie().getTitle())
                .theaterId(show.getScreen().getTheater().getId())
                .theaterName(show.getScreen().getTheater().getName())
                .screenName(show.getScreen().getScreenName())
                .totalSeats(seats.size())
                .seatStatusMap(seatStatusMap)
                .build();
    }

    public BookingResponse buildBookingResponse(Booking booking) {
        BookingResponse response = modelMapper.map(booking, BookingResponse.class);
        response.setBookingId(booking.getId());
        setShowDetails(response, booking.getShow());
        setSeatNumbers(response, booking);
        return response;
    }

    public void setShowDetails(BookingResponse response, Show show) {
        response.setShowId(show.getId());
        response.setMovieId(show.getMovie().getId());
        response.setMovieTitle(show.getMovie().getTitle());
        response.setTheaterId(show.getScreen().getTheater().getId());
        response.setTheaterName(show.getScreen().getTheater().getName());
        response.setScreenName(show.getScreen().getScreenName());
        response.setShowTime(show.getShowTime());
    }

    public void setSeatNumbers(BookingResponse response, Booking booking) {
        List<String> seatNumbers = booking.getBookingSeats().stream()
                .map(bs -> bs.getSeat().getSeatNumber())
                .collect(Collectors.toList());
        response.setSeatNumbers(seatNumbers);
        response.setNumberOfSeats(seatNumbers.size());
    }
}
