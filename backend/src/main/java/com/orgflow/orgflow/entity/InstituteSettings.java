package com.orgflow.orgflow.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "institute_settings")
public class InstituteSettings {
    @Id
    public Long id = 1L;

    @Column(nullable = false, name = "institute_name")
    public String instituteName;

    public String address;
    public String contactNumber;
    public String email;
    public String currency = "INR";
    @Column(length = 1000)
    public String receiptFooter;

    public InstituteSettings() {
    }
}
