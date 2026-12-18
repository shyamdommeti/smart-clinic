package com.clinic.service;

import com.clinic.dto.*;
import com.clinic.entity.*;
import com.clinic.exception.*;
import com.clinic.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DoctorService {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppointmentRepository appointmentRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    @Transactional
    public DoctorResponse register(DoctorRegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new DuplicateResourceException("Email already registered");
        }
        User user = new User();
        user.setName(req.name());
        user.setEmail(req.email());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setRole(Role.DOCTOR);
        userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(user);
        doctor.setSpecialization(req.specialization());
        doctor.setExperienceYears(req.experienceYears());
        return toResponse(doctorRepository.save(doctor));
    }

    public List<DoctorResponse> getAll() {
        return doctorRepository.findAll().stream().map(this::toResponse).toList();
    }

    public DoctorResponse getById(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public DoctorResponse update(Long id, DoctorUpdateRequest req) {
        Doctor doctor = find(id);
        doctor.getUser().setName(req.name());
        doctor.setSpecialization(req.specialization());
        doctor.setExperienceYears(req.experienceYears());
        return toResponse(doctorRepository.save(doctor));
    }

    @Transactional
    public void delete(Long id) {
        Doctor doctor = find(id);
        if (appointmentRepository.existsByDoctorId(id)) {
            throw new DuplicateResourceException("Cannot delete a doctor who has appointments");
        }
        availabilityRepository.deleteByDoctorId(id);
        doctorRepository.delete(doctor);
        userRepository.delete(doctor.getUser());
    }

    private Doctor find(Long id) {
        return doctorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found with id " + id));
    }

    private DoctorResponse toResponse(Doctor d) {
        return new DoctorResponse(d.getId(), d.getUser().getName(), d.getUser().getEmail(),
                d.getSpecialization(), d.getExperienceYears());
    }
}