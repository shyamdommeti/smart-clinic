package com.clinic.service;

import com.clinic.dto.*;
import com.clinic.entity.*;
import com.clinic.exception.*;
import com.clinic.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final AvailabilityService availabilityService;

    @Transactional
    public AppointmentResponse book(AppointmentRequest req) {
        // Locks the doctor row: simultaneous bookings for this doctor wait their turn
        Doctor doctor = doctorRepository.findByIdForUpdate(req.doctorId())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id " + req.doctorId()));
        Patient patient = patientRepository.findById(req.patientId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id " + req.patientId()));

        LocalDate date = req.appointmentDate();
        LocalTime slot = req.slotTime();

        if (date.equals(LocalDate.now()) && slot.isBefore(LocalTime.now())) {
            throw new InvalidRequestException("That time has already passed");
        }
        if (!availabilityService.generateSlots(doctor.getId(), date).contains(slot)) {
            throw new InvalidRequestException("Doctor is not available at that time. Check the free slots first");
        }
        if (appointmentRepository.existsByDoctorIdAndAppointmentDateAndSlotTimeAndStatus(
                doctor.getId(), date, slot, AppointmentStatus.BOOKED)) {
            throw new DuplicateResourceException("This slot is already booked");
        }
        if (appointmentRepository.existsByPatientIdAndAppointmentDateAndSlotTimeAndStatus(
                patient.getId(), date, slot, AppointmentStatus.BOOKED)) {
            throw new DuplicateResourceException("Patient already has an appointment at this time");
        }

        int nextQueue = appointmentRepository.findMaxQueueNumber(doctor.getId(), date) + 1;

        Appointment a = new Appointment();
        a.setDoctor(doctor);
        a.setPatient(patient);
        a.setAppointmentDate(date);
        a.setSlotTime(slot);
        a.setQueueNumber(nextQueue);
        a.setStatus(AppointmentStatus.BOOKED);
        a.setActive(true);
        return toResponse(appointmentRepository.save(a));
    }

    public List<AppointmentResponse> getAll() {
        return appointmentRepository.findAll().stream().map(this::toResponse).toList();
    }

    public AppointmentResponse getById(Long id) {
        return toResponse(find(id));
    }

    public List<AppointmentResponse> getByPatient(Long patientId) {
        return appointmentRepository.findByPatientId(patientId).stream().map(this::toResponse).toList();
    }

    public List<AppointmentResponse> getByDoctor(Long doctorId) {
        return appointmentRepository.findByDoctorId(doctorId).stream().map(this::toResponse).toList();
    }

    public List<AppointmentResponse> getQueue(Long doctorId, LocalDate date) {
        return appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusOrderByQueueNumberAsc(doctorId, date, AppointmentStatus.BOOKED)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AppointmentResponse cancel(Long id) {
        Appointment a = find(id);
        if (a.getStatus() != AppointmentStatus.BOOKED) {
            throw new InvalidRequestException("Only booked appointments can be cancelled");
        }
        a.setStatus(AppointmentStatus.CANCELLED);
        a.setActive(null); // frees the slot for someone else
        return toResponse(appointmentRepository.save(a));
    }

    @Transactional
    public AppointmentResponse complete(Long id) {
        Appointment a = find(id);
        if (a.getStatus() != AppointmentStatus.BOOKED) {
            throw new InvalidRequestException("Only booked appointments can be completed");
        }
        a.setStatus(AppointmentStatus.COMPLETED);
        return toResponse(appointmentRepository.save(a));
    }

    private Appointment find(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found with id " + id));
    }

    private AppointmentResponse toResponse(Appointment a) {
        return new AppointmentResponse(a.getId(),
                a.getDoctor().getId(), a.getDoctor().getUser().getName(),
                a.getPatient().getId(), a.getPatient().getUser().getName(),
                a.getAppointmentDate(), a.getSlotTime(),
                a.getQueueNumber(), a.getStatus());
    }
}