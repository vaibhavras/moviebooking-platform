package com.moviebooking.repository;

import com.moviebooking.enums.SeatStatus;
import com.moviebooking.entity.Seat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeatRepository extends JpaRepository<Seat, Long> {
    
    @Query("SELECT s FROM Seat s WHERE s.show.id = :showId")
    List<Seat> findByShowId(@Param("showId") Long showId);
    
    @Query("SELECT s FROM Seat s WHERE s.show.id = :showId AND s.seatNumber IN :seatNumbers")
    List<Seat> findByShowIdAndSeatNumbers(@Param("showId") Long showId, 
                                          @Param("seatNumbers") List<String> seatNumbers);
    
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Seat s WHERE s.show.id = :showId AND s.seatNumber IN :seatNumbers " +
           "AND s.status = :status")
    List<Seat> findAndLockAvailableSeats(@Param("showId") Long showId,
                                        @Param("seatNumbers") List<String> seatNumbers,
                                        @Param("status") SeatStatus status);

}
