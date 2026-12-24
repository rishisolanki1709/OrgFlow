package com.orgflow.orgflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "staff")
public class Staff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true, length = 80)
    public String username;

    @Column(nullable = false, name = "password_hash")
    public String passwordHash;

    @Column(nullable = false, name = "full_name")
    public String fullName;

    @Column(unique = true, name = "employee_id")
    public String employeeId;

    public String mobile;
    public String email;
    public String designation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    public Role role;

    @Column(name = "joining_date")
    public LocalDate joiningDate;

    @Column(nullable = false)
    public boolean active = true;

    public Staff() {
    }
}
