package com.clinic.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRequest(
        @NotNull(message = "Doctor id is required") Long doctorId,
        @NotNull(message = "Patient id is required") Long patientId,
        @NotNull(message = "Date is required") @FutureOrPresent(message = "Date cannot be in the past") LocalDate appointmentDate,
        @NotNull(message = "Slot time is required") LocalTime slotTime
) {}