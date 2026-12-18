package com.clinic.service;

import com.clinic.dto.*;
import com.clinic.entity.*;
import com.clinic.exception.*;
import com.clinic.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class AvailabilityService {

    private final DoctorAvailabilityRepository availabilityRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    @Transactional
    public AvailabilityResponse add(Long doctorId, AvailabilityRequest req) {
        Doctor doctor = findDoctor(doctorId);

        if (!req.endTime().isAfter(req.startTime())) {
            throw new InvalidRequestException("End time must be after start time");
        }
        int slot = req.slotMinutes() == null ? 15 : req.slotMinutes();
        long window = Duration.between(req.startTime(), req.endTime()).toMinutes();
        if (window < slot) {
            throw new InvalidRequestException("Time window is shorter than one slot");
        }

        boolean overlaps = availabilityRepository
                .findByDoctorIdAndDayOfWeek(doctorId, req.dayOfWeek()).stream()
                .anyMatch(a -> req.startTime().isBefore(a.getEndTime())
                        && req.endTime().isAfter(a.getStartTime()));
        if (overlaps) {
            throw new DuplicateResourceException("This overlaps with existing availability for that day");
        }

        DoctorAvailability a = new DoctorAvailability();
        a.setDoctor(doctor);
        a.setDayOfWeek(req.dayOfWeek());
        a.setStartTime(req.startTime());
        a.setEndTime(req.endTime());
        a.setSlotMinutes(slot);
        return toResponse(availabilityRepository.save(a));
    }

    public List<AvailabilityResponse> getForDoctor(Long doctorId) {
        findDoctor(doctorId);
        return availabilityRepository.findByDoctorId(doctorId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public void delete(Long id) {
        DoctorAvailability a = availabilityRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Availability not found with id " + id));
        availabilityRepository.delete(a);
    }

    /** Every slot the doctor works on that date (booked or not). */
    public List<LocalTime> generateSlots(Long doctorId, LocalDate date) {
        List<LocalTime> slots = new ArrayList<>();
        for (DoctorAvailability w : availabilityRepository.findByDoctorIdAndDayOfWeek(doctorId, date.getDayOfWeek())) {
            int step = w.getSlotMinutes();
            int start = w.getStartTime().toSecondOfDay() / 60;
            int end = w.getEndTime().toSecondOfDay() / 60;
            for (int m = start; m + step <= end; m += step) {
                slots.add(LocalTime.of(m / 60, m % 60));
            }
        }
        Collections.sort(slots);
        return slots;
    }

    /** Slots that are still free: not booked and not already in the past. */
    public SlotsResponse getFreeSlots(Long doctorId, LocalDate date) {
        findDoctor(doctorId);
        if (date.isBefore(LocalDate.now())) {
            return new SlotsResponse(doctorId, date, List.of());
        }
        Set<LocalTime> booked = new HashSet<>();
        appointmentRepository
                .findByDoctorIdAndAppointmentDateAndStatusOrderByQueueNumberAsc(doctorId, date, AppointmentStatus.BOOKED)
                .forEach(a -> booked.add(a.getSlotTime()));

        boolean today = date.equals(LocalDate.now());
        LocalTime now = LocalTime.now();

        List<LocalTime> free = generateSlots(doctorId, date).stream()
                .filter(t -> !booked.contains(t))
                .filter(t -> !(today && t.isBefore(now)))
                .toList();
        return new SlotsResponse(doctorId, date, free);
    }

    private Doctor findDoctor(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id " + id));
    }

    private AvailabilityResponse toResponse(DoctorAvailability a) {
        return new AvailabilityResponse(a.getId(), a.getDoctor().getId(), a.getDayOfWeek(),
                a.getStartTime(), a.getEndTime(), a.getSlotMinutes());
    }
    public Long doctorIdOf(Long availabilityId) {
        return availabilityRepository.findById(availabilityId)
                .orElseThrow(() -> new ResourceNotFoundException("Availability not found with id " + availabilityId))
                .getDoctor().getId();
    }
}