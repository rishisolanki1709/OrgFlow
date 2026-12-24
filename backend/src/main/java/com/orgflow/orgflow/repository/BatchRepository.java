package com.orgflow.orgflow.repository;

import com.orgflow.orgflow.entity.Batch;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BatchRepository extends JpaRepository<Batch, Long> {
    List<Batch> findByCourseId(Long courseId);
    List<Batch> findByAssignedTeacherId(Long teacherId);
    long countByCourseId(Long courseId);
    long countByAssignedTeacherId(Long teacherId);
}
