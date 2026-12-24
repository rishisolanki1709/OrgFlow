package com.orgflow.orgflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "courses")
public class Course {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, unique = true)
    public String name;

    @Column(length = 2000)
    public String description;

    @Column(name = "duration_months")
    public Integer durationMonths;

    @Column(name = "default_fee", nullable = false, precision = 12, scale = 2)
    public BigDecimal defaultFee = BigDecimal.ZERO;

    @Column(nullable = false)
    public boolean active = true;

    public Course() {
    }
}
