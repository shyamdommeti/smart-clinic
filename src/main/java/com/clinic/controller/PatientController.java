package com.clinic.controller;

import com.clinic.dto.*;
import com.clinic.entity.Role;
import com.clinic.service.CurrentUser;
import com.clinic.service.PatientService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/patients")
@RequiredArgsConstructor
public class PatientController {

    private final PatientService patientService;
    private final CurrentUser currentUser;

    @GetMapping
    public List<PatientResponse> getAll() { return patientService.getAll(); }

    @GetMapping("/{id}")
    public PatientResponse getById(@PathVariable Long id) {
        checkOwn(id);
        return patientService.getById(id);
    }

    @PutMapping("/{id}")
    public PatientResponse update(@PathVariable Long id, @Valid @RequestBody PatientUpdateRequest req) {
        checkOwn(id);
        return patientService.update(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        patientService.delete(id);
        return ResponseEntity.noContent().build();
    }

    private void checkOwn(Long id) {
        if (currentUser.is(Role.PATIENT) && !Objects.equals(currentUser.patientId(), id)) {
            throw new AccessDeniedException("Not your profile");
        }
    }
}