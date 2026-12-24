package com.orgflow.orgflow.repository;

import com.orgflow.orgflow.entity.Student;
import com.orgflow.orgflow.entity.StudentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    Optional<Student> findByAdmissionNumber(String admissionNumber);
    boolean existsByAdmissionNumber(String admissionNumber);
    List<Student> findByBatchId(Long batchId);
    List<Student> findByCourseId(Long courseId);
    long countByStatus(StudentStatus status);
    long countByBatchId(Long batchId);
    long countByCourseId(Long courseId);
}
