package com.clinic.service;

import com.clinic.entity.Doctor;
import com.clinic.entity.Patient;
import com.clinic.entity.Role;
import com.clinic.entity.User;
import com.clinic.repository.DoctorRepository;
import com.clinic.repository.PatientRepository;
import com.clinic.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUser {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;

    public User user() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new AccessDeniedException("User no longer exists"));
    }

    public boolean is(Role role) {
        return user().getRole() == role;
    }

    public Long patientId() {
        return patientRepository.findByUserId(user().getId()).map(Patient::getId).orElse(null);
    }

    public Long doctorId() {
        return doctorRepository.findByUserId(user().getId()).map(Doctor::getId).orElse(null);
    }
}