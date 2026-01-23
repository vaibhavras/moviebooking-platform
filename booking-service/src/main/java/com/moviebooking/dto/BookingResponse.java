package com.moviebooking.dto;

import com.moviebooking.enums.BookingStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {
    private Long bookingId;
    private String bookingReference;
    private Long showId;
    private Long movieId;
    private String movieTitle;
    private Long theaterId;
    private String theaterName;
    private String screenName;
    private LocalDateTime showTime;
    private List<String> seatNumbers;
    private Integer numberOfSeats;
    private BigDecimal totalAmount;
    private BookingStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime expiresAt;
}
