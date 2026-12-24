package com.orgflow.orgflow.repository;

import com.orgflow.orgflow.entity.Attendance;
import com.orgflow.orgflow.entity.AttendanceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByAttendanceDate(LocalDate attendanceDate);
    List<Attendance> findByBatchIdAndAttendanceDate(Long batchId, LocalDate attendanceDate);
    List<Attendance> findByStudentIdOrderByAttendanceDateDesc(Long studentId);
    List<Attendance> findByAttendanceDateBetween(LocalDate from, LocalDate to);
    Optional<Attendance> findByStudentIdAndAttendanceDate(Long studentId, LocalDate attendanceDate);
    boolean existsByStudentIdAndAttendanceDate(Long studentId, LocalDate attendanceDate);
    boolean existsByStudentId(Long studentId);
    long countByAttendanceDateAndStatus(LocalDate attendanceDate, AttendanceStatus status);
}
