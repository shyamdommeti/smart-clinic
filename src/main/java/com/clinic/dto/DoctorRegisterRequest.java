package com.clinic.dto;

import jakarta.validation.constraints.*;

public record DoctorRegisterRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
        @NotBlank(message = "Password is required") @Size(min = 6, message = "Password must be at least 6 characters") String password,
        @NotBlank(message = "Specialization is required") String specialization,
        @Min(value = 0, message = "Experience cannot be negative") Integer experienceYears
) {}