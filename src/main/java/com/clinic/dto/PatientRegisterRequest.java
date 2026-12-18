package com.clinic.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record PatientRegisterRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Email is required") @Email(message = "Invalid email") String email,
        @NotBlank(message = "Password is required") @Size(min = 6, message = "Password must be at least 6 characters") String password,
        @Pattern(regexp = "\\d{10}", message = "Phone must be 10 digits") String phone,
        @Past(message = "Date of birth must be in the past") LocalDate dateOfBirth
) {}