package com.clinic.dto;

import com.clinic.entity.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentResponse(
        Long id, Long doctorId, String doctorName,
        Long patientId, String patientName,
        LocalDate appointmentDate, LocalTime slotTime,
        Integer queueNumber, AppointmentStatus status
) {}