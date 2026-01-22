package com.moviebooking.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShowSeatAvailabilityResponse {
    private Long showId;
    private Long movieId;
    private String movieTitle;
    private Long theaterId;
    private String theaterName;
    private String screenName;
    private Integer totalSeats;
    private Map<String, String> seatStatusMap; // seatNumber -> status
}
