package com.clinic.dto;

import jakarta.validation.constraints.*;
import java.time.DayOfWeek;
import java.time.LocalTime;

public record AvailabilityRequest(
        @NotNull(message = "Day of week is required") DayOfWeek dayOfWeek,
        @NotNull(message = "Start time is required") LocalTime startTime,
        @NotNull(message = "End time is required") LocalTime endTime,
        @Min(value = 5, message = "Slot must be at least 5 minutes")
        @Max(value = 120, message = "Slot cannot exceed 120 minutes") Integer slotMinutes
) {}