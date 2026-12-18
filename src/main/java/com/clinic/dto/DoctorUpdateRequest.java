package com.clinic.dto;

import jakarta.validation.constraints.*;

public record DoctorUpdateRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Specialization is required") String specialization,
        @Min(value = 0, message = "Experience cannot be negative") Integer experienceYears
) {}