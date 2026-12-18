package com.clinic.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record SlotsResponse(Long doctorId, LocalDate date, List<LocalTime> freeSlots) {}