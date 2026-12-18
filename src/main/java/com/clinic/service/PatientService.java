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
public class PatientService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppointmentRepository appointmentRepository;
    @Transactional
    public PatientResponse register(PatientRegisterRequest req) {
        if (userRepository.existsByEmail(req.email())) {
            throw new DuplicateResourceException("Email already registered");
        }
        User user = new User();
        user.setName(req.name());
        user.setEmail(req.email());
        user.setPassword(passwordEncoder.encode(req.password()));
        user.setRole(Role.PATIENT);
        userRepository.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setPhone(req.phone());
        patient.setDateOfBirth(req.dateOfBirth());
        return toResponse(patientRepository.save(patient));
    }

    public List<PatientResponse> getAll() {
        return patientRepository.findAll().stream().map(this::toResponse).toList();
    }

    public PatientResponse getById(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public PatientResponse update(Long id, PatientUpdateRequest req) {
        Patient patient = find(id);
        patient.getUser().setName(req.name());
        patient.setPhone(req.phone());
        patient.setDateOfBirth(req.dateOfBirth());
        return toResponse(patientRepository.save(patient));
    }

    @Transactional
    public void delete(Long id) {
        Patient patient = find(id);
        if (appointmentRepository.existsByPatientId(id)) {
            throw new DuplicateResourceException("Cannot delete a patient who has appointments");
        }
        patientRepository.delete(patient);
        userRepository.delete(patient.getUser());
    }

    private Patient find(Long id) {
        return patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with id " + id));
    }

    private PatientResponse toResponse(Patient p) {
        return new PatientResponse(p.getId(), p.getUser().getName(), p.getUser().getEmail(),
                p.getPhone(), p.getDateOfBirth());
    }
}