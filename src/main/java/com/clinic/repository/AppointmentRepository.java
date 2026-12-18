package com.clinic.repository;

import com.clinic.entity.Appointment;
import com.clinic.entity.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    boolean existsByDoctorIdAndAppointmentDateAndSlotTimeAndStatus(
            Long doctorId, LocalDate date, LocalTime slot, AppointmentStatus status);

    boolean existsByPatientIdAndAppointmentDateAndSlotTimeAndStatus(
            Long patientId, LocalDate date, LocalTime slot, AppointmentStatus status);

    boolean existsByDoctorId(Long doctorId);

    boolean existsByPatientId(Long patientId);

    List<Appointment> findByPatientId(Long patientId);

    List<Appointment> findByDoctorId(Long doctorId);

    List<Appointment> findByDoctorIdAndAppointmentDateAndStatusOrderByQueueNumberAsc(
            Long doctorId, LocalDate date, AppointmentStatus status);

    @Query("select coalesce(max(a.queueNumber), 0) from Appointment a " +
            "where a.doctor.id = :doctorId and a.appointmentDate = :date")
    int findMaxQueueNumber(@Param("doctorId") Long doctorId, @Param("date") LocalDate date);
}