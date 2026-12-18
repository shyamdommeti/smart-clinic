package com.clinic.controller;

import com.clinic.dto.*;
import com.clinic.entity.Role;
import com.clinic.service.CurrentUser;
import com.clinic.service.DoctorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/doctors")
@RequiredArgsConstructor
public class DoctorController {

    private final DoctorService doctorService;
    private final CurrentUser currentUser;

    @GetMapping
    public List<DoctorResponse> getAll() { return doctorService.getAll(); }

    @GetMapping("/{id}")
    public DoctorResponse getById(@PathVariable Long id) { return doctorService.getById(id); }

    @PutMapping("/{id}")
    public DoctorResponse update(@PathVariable Long id, @Valid @RequestBody DoctorUpdateRequest req) {
        if (currentUser.is(Role.DOCTOR) && !Objects.equals(currentUser.doctorId(), id)) {
            throw new AccessDeniedException("Not your profile");
        }
        return doctorService.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        doctorService.delete(id);
        return ResponseEntity.noContent().build();
    }
}