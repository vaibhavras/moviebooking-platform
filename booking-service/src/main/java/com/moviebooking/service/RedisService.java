package com.moviebooking.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Slf4j
public class RedisService {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String SEAT_LOCK_PREFIX = "seat:lock:";
    private static final int SEAT_LOCK_TIMEOUT_MINUTES = 10;

    /**
     * Acquire a Redis lock for a seat
     * @param seatId The seat ID
     * @return true if lock was acquired, false otherwise
     */
    public boolean acquireLock(Long seatId) {
        String lockKey = SEAT_LOCK_PREFIX + seatId;
        Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                lockKey,
                "locked",
                SEAT_LOCK_TIMEOUT_MINUTES,
                TimeUnit.MINUTES
        );
        return Boolean.TRUE.equals(acquired);
    }

    /**
     * Release a Redis lock for a seat
     * @param seatId The seat ID
     */
    public void releaseLock(Long seatId) {
        String lockKey = SEAT_LOCK_PREFIX + seatId;
        redisTemplate.delete(lockKey);
    }

    /**
     * Release multiple Redis locks
     * @param seatIds List of seat IDs
     */
    public void releaseLocks(List<Long> seatIds) {
        seatIds.forEach(this::releaseLock);
    }

    /**
     * Release Redis locks for seats from a booking
     * @param seatIds List of seat IDs from booking
     */
    public void releaseLocksForBooking(List<Long> seatIds) {
        releaseLocks(seatIds);
    }
}
