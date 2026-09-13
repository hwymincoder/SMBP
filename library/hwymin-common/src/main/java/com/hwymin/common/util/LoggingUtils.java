package com.hwymin.common.util;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class LoggingUtils {
    
    /**
     * Calculates the elapsed time in milliseconds from the given start time to the current time.
     *
     * @param startTime The start time in milliseconds (e.g., System.currentTimeMillis()).
     * @return The elapsed time in milliseconds.
     */
    public static long getElapsedMs(long startTime) {
        return System.currentTimeMillis() - startTime;
    }
    
    /**
     * Calculates the elapsed time in milliseconds between start time and end time.
     *
     * @param startTime The start time in milliseconds.
     * @param endTime   The end time in milliseconds.
     * @return The elapsed time in milliseconds.
     */
    public static long getElapsedMs(long startTime, long endTime) {
        return endTime - startTime;
    }
    
    /**
     * Calculates the elapsed time in milliseconds from the given start time to the current time.
     *
     * @param startTime the start time as a LocalDateTime
     * @return the elapsed time in milliseconds
     */
    public static long getElapsedMs(LocalDateTime startTime) {
        return getElapsedMs(startTime, LocalDateTime.now());
    }
    
    /**
     * Calculates the elapsed time in milliseconds between two given times.
     *
     * @param startTime the start time as a LocalDateTime
     * @param endTime   the end time as a LocalDateTime
     * @return the elapsed time in milliseconds
     */
    public static long getElapsedMs(LocalDateTime startTime, LocalDateTime endTime) {
        return ChronoUnit.MILLIS.between(startTime, endTime);
    }
}
