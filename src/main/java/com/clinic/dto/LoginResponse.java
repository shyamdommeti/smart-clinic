package com.clinic.dto;

public record LoginResponse(String token, String role, String name, Long userId, Long profileId) {}