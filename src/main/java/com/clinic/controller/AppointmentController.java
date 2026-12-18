package com.clinic.controller;

import com.clinic.dto.*;
import com.clinic.entity.Role;
import com.clinic.service.AppointmentService;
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
@RequestMapping("/api/appointments")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final CurrentUser currentUser;

    @PostMapping
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody AppointmentRequest req) {
        AppointmentRequest safe = req;
        if (currentUser.is(Role.PATIENT)) { // patients can only book for themselves
            safe = new AppointmentRequest(req.doctorId(), currentUser.patientId(),
                    req.appointmentDate(), req.slotTime());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(appointmentService.book(safe));
    }

    @GetMapping
    public List<AppointmentResponse> getAll() { return appointmentService.getAll(); }

    @GetMapping("/queue")
    public List<AppointmentResponse> queue(@RequestParam Long doctorId,
                                           @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        requireDoctorAccess(doctorId);
        return appointmentService.getQueue(doctorId, date);
    }

    @GetMapping("/{id}")
    public AppointmentResponse getById(@PathVariable Long id) {
        AppointmentResponse a = appointmentService.getById(id);
        requireParticipant(a);
        return a;
    }

    @GetMapping("/patient/{patientId}")
    public List<AppointmentResponse> byPatient(@PathVariable Long patientId) {
        if (!currentUser.is(Role.ADMIN)
                && !(currentUser.is(Role.PATIENT) && Objects.equals(currentUser.patientId(), patientId))) {
            throw new AccessDeniedException("Not your appointments");
        }
        return appointmentService.getByPatient(patientId);
    }

    @GetMapping("/doctor/{doctorId}")
    public List<AppointmentResponse> byDoctor(@PathVariable Long doctorId) {
        requireDoctorAccess(doctorId);
        return appointmentService.getByDoctor(doctorId);
    }

    @PutMapping("/{id}/cancel")
    public AppointmentResponse cancel(@PathVariable Long id) {
        requireParticipant(appointmentService.getById(id));
        return appointmentService.cancel(id);
    }

    @PutMapping("/{id}/complete")
    public AppointmentResponse complete(@PathVariable Long id) {
        requireParticipant(appointmentService.getById(id));
        return appointmentService.complete(id);
    }

    private void requireDoctorAccess(Long doctorId) {
        if (currentUser.is(Role.ADMIN)) return;
        if (currentUser.is(Role.DOCTOR) && Objects.equals(currentUser.doctorId(), doctorId)) return;
        throw new AccessDeniedException("Not your queue");
    }

    private void requireParticipant(AppointmentResponse a) {
        if (currentUser.is(Role.ADMIN)) return;
        if (currentUser.is(Role.PATIENT) && Objects.equals(currentUser.patientId(), a.patientId())) return;
        if (currentUser.is(Role.DOCTOR) && Objects.equals(currentUser.doctorId(), a.doctorId())) return;
        throw new AccessDeniedException("Not your appointment");
    }
}