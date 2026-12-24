package com.orgflow.orgflow.repository;

import com.orgflow.orgflow.entity.Role;
import com.orgflow.orgflow.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StaffRepository extends JpaRepository<Staff, Long> {
    Optional<Staff> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByEmployeeId(String employeeId);
    long countByActiveTrue();
    List<Staff> findByRoleAndActiveTrue(Role role);
}
