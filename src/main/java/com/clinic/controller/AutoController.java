package com.clinic.controller;

import com.clinic.dto.*;
import com.clinic.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AutoController {

    private final PatientService patientService;
    private final DoctorService doctorService;
    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    @PostMapping("/register/patient")
    public ResponseEntity<PatientResponse> registerPatient(@Valid @RequestBody PatientRegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(patientService.register(req));
    }

    @PostMapping("/register/doctor")
    public ResponseEntity<DoctorResponse> registerDoctor(@Valid @RequestBody DoctorRegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(doctorService.register(req));
    }
}