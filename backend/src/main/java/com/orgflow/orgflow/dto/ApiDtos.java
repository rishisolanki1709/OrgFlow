package com.orgflow.orgflow.dto;

import com.orgflow.orgflow.entity.AttendanceStatus;
import com.orgflow.orgflow.entity.EnquiryStatus;
import com.orgflow.orgflow.entity.PaymentMethod;
import com.orgflow.orgflow.entity.Role;
import com.orgflow.orgflow.entity.StudentStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public final class ApiDtos {
    private ApiDtos() {
    }

    public record EnquiryRequest(
            @NotBlank String fullName,
            @NotBlank String mobile,
            @Email String email,
            Long interestedCourseId,
            String source,
            LocalDate enquiryDate,
            LocalDate followUpDate,
            Long assignedEmployeeId,
            String notes,
            EnquiryStatus status
    ) {
    }

    public record AdmissionRequest(
            @NotNull @Positive Long courseId,
            @NotNull @Positive Long batchId,
            @DecimalMin("0.00") BigDecimal totalFee,
            @DecimalMin("0.00") BigDecimal discount
    ) {
    }

    public record StudentRequest(
            @NotBlank String fullName,
            @NotBlank String mobile,
            @Email String email,
            String address,
            @NotNull @Positive Long courseId,
            @NotNull @Positive Long batchId,
            @DecimalMin("0.00") BigDecimal totalFee,
            @DecimalMin("0.00") BigDecimal discount,
            StudentStatus status
    ) {
    }

    public record CourseRequest(
            @NotBlank String name,
            String description,
            @NotNull @Positive Integer durationMonths,
            @NotNull @DecimalMin("0.00") BigDecimal defaultFee,
            boolean active
    ) {
    }

    public record BatchRequest(
            @NotBlank String name,
            @NotNull @Positive Long courseId,
            Long teacherId,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            @NotBlank String timing,
            boolean active
    ) {
    }

    public record AttendanceEntryRequest(
            @NotNull @Positive Long studentId,
            @NotNull AttendanceStatus status
    ) {
    }

    public record AttendanceRequest(
            @NotNull @Positive Long batchId,
            @NotNull LocalDate date,
            @NotEmpty List<@Valid AttendanceEntryRequest> entries
    ) {
    }

    public record AttendanceUpdateRequest(@NotNull AttendanceStatus status) {
    }

    public record PaymentRequest(
            @NotNull @Positive Long studentId,
            @NotNull @DecimalMin(value = "0.01") BigDecimal amount,
            @NotNull PaymentMethod method,
            String transactionReference
    ) {
    }

    public record StaffRequest(
            @NotBlank String username,
            String password,
            @NotBlank String fullName,
            @NotBlank String employeeId,
            @NotBlank String mobile,
            @Email String email,
            @NotBlank String designation,
            @NotNull Role role,
            @NotNull LocalDate joiningDate,
            boolean active
    ) {
    }

    public record SettingsRequest(
            @NotBlank String instituteName,
            String address,
            String contactNumber,
            @Email String email,
            @NotBlank String currency,
            String receiptFooter
    ) {
    }
}
