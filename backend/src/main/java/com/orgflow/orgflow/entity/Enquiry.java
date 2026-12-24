package com.orgflow.orgflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "enquiries")
public class Enquiry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    @Column(nullable = false, name = "full_name")
    public String fullName;

    @Column(nullable = false)
    public String mobile;

    public String email;
    public String source;
    public LocalDate enquiryDate;
    public LocalDate followUpDate;
    @Column(length = 2000)
    public String notes;
    public Long convertedStudentId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "interested_course_id")
    public Course interestedCourse;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_employee_id")
    public Staff assignedEmployee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    public EnquiryStatus status = EnquiryStatus.NEW;

    public Enquiry() {
    }
}
