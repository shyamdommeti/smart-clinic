package com.clinic.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record PatientUpdateRequest(
        @NotBlank(message = "Name is required") String name,
        @Pattern(regexp = "\\d{10}", message = "Phone must be 10 digits") String phone,
        @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth
) {}