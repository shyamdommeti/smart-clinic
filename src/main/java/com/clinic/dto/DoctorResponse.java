package com.clinic.dto;

public record DoctorResponse(Long id, String name, String email, String specialization, Integer experienceYears) {}