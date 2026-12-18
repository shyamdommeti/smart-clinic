package com.clinic.controller;

import com.clinic.dto.*;
import com.clinic.entity.Role;
import com.clinic.service.AvailabilityService;
import com.clinic.service.CurrentUser;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@RestController
@RequiredArgsConstructor
public class AvailabilityController {

    private final AvailabilityService availabilityService;
    private final CurrentUser currentUser;

    @PostMapping("/api/doctors/{doctorId}/availability")
    public ResponseEntity<AvailabilityResponse> add(@PathVariable Long doctorId,
                                                    @Valid @RequestBody AvailabilityRequest req) {
        requireOwnDoctor(doctorId);
        return ResponseEntity.status(HttpStatus.CREATED).body(availabilityService.add(doctorId, req));
    }

    @GetMapping("/api/doctors/{doctorId}/availability")
    public List<AvailabilityResponse> list(@PathVariable Long doctorId) {
        return availabilityService.getForDoctor(doctorId);
    }

    @DeleteMapping("/api/availability/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        requireOwnDoctor(availabilityService.doctorIdOf(id));
        availabilityService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/doctors/{doctorId}/slots")
    public SlotsResponse freeSlots(@PathVariable Long doctorId,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return availabilityService.getFreeSlots(doctorId, date);
    }

    private void requireOwnDoctor(Long doctorId) {
        if (currentUser.is(Role.ADMIN)) return;
        if (currentUser.is(Role.DOCTOR) && Objects.equals(currentUser.doctorId(), doctorId)) return;
        throw new AccessDeniedException("Not your schedule");
    }
}