package com.orgflow.orgflow.service;

import com.orgflow.orgflow.entity.Attendance;
import com.orgflow.orgflow.entity.AttendanceStatus;
import com.orgflow.orgflow.entity.Batch;
import com.orgflow.orgflow.entity.Course;
import com.orgflow.orgflow.entity.Payment;
import com.orgflow.orgflow.entity.PaymentMethod;
import com.orgflow.orgflow.entity.Role;
import com.orgflow.orgflow.entity.Staff;
import com.orgflow.orgflow.entity.Student;
import com.orgflow.orgflow.repository.AttendanceRepository;
import com.orgflow.orgflow.repository.BatchRepository;
import com.orgflow.orgflow.repository.CourseRepository;
import com.orgflow.orgflow.repository.EnquiryRepository;
import com.orgflow.orgflow.repository.InstituteSettingsRepository;
import com.orgflow.orgflow.repository.PaymentRepository;
import com.orgflow.orgflow.repository.StaffRepository;
import com.orgflow.orgflow.repository.StudentRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InstituteServiceNullDataTest {
    @Test
    void studentMappingHandlesMissingCourseAndBatchIds() {
        Staff admin = admin();
        Student student = new Student();
        student.id = 10L;
        student.fullName = "Alex Student";
        student.course = new Course();
        student.batch = new Batch();

        StaffRepository staff = mock(StaffRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        PaymentRepository payments = mock(PaymentRepository.class);
        when(staff.findById(admin.id)).thenReturn(Optional.of(admin));
        when(students.findAll()).thenReturn(List.of(student));
        when(payments.sumByStudentId(student.id)).thenReturn(BigDecimal.ZERO);

        Map<String, Object> result = service(staff, students, payments).listStudents(
                admin.id, null, null, null, null).get(0);

        assertNull(result.get("courseId"));
        assertNull(result.get("course"));
        assertNull(result.get("batchId"));
        assertNull(result.get("batch"));
        assertTrue(service(staff, students, payments)
                .listStudents(admin.id, null, 99L, 99L, null).isEmpty());
    }

    @Test
    void dashboardHandlesStudentWithUnpersistedCourseReference() {
        Staff admin = admin();
        Student student = new Student();
        student.id = 11L;
        student.fullName = "Alex Student";
        student.course = new Course();

        StaffRepository staff = mock(StaffRepository.class);
        CourseRepository courses = mock(CourseRepository.class);
        StudentRepository students = mock(StudentRepository.class);
        PaymentRepository payments = mock(PaymentRepository.class);
        when(staff.findById(admin.id)).thenReturn(Optional.of(admin));
        when(students.findAll()).thenReturn(List.of(student));
        when(courses.findAll()).thenReturn(List.of(new Course()));
        when(payments.sumByStudentId(student.id)).thenReturn(BigDecimal.ZERO);

        InstituteService service = new InstituteService(staff, courses, mock(BatchRepository.class),
                mock(EnquiryRepository.class), students, mock(AttendanceRepository.class), payments,
                mock(InstituteSettingsRepository.class));

        assertEquals(1, service.dashboard(admin.id).get("totalStudents"));
    }

    @Test
    void paymentMappingHandlesStudentWithoutCourse() {
        Staff admin = admin();
        Student student = new Student();
        student.id = 20L;
        student.fullName = "Alex Student";
        student.totalFee = new BigDecimal("500.00");
        Payment payment = new Payment();
        payment.id = 30L;
        payment.student = student;
        payment.paidAt = LocalDateTime.now();
        payment.amount = new BigDecimal("100.00");
        payment.method = PaymentMethod.CASH;
        Payment orphanPayment = new Payment();
        orphanPayment.id = 31L;
        orphanPayment.paidAt = LocalDateTime.now().minusDays(1);
        orphanPayment.amount = BigDecimal.TEN;
        orphanPayment.method = PaymentMethod.CASH;

        StaffRepository staff = mock(StaffRepository.class);
        PaymentRepository payments = mock(PaymentRepository.class);
        when(staff.findById(admin.id)).thenReturn(Optional.of(admin));
        when(payments.findAll()).thenReturn(List.of(payment, orphanPayment));
        when(payments.sumByStudentId(student.id)).thenReturn(payment.amount);

        List<Map<String, Object>> results = service(staff, mock(StudentRepository.class), payments)
                .listPayments(admin.id, null);
        Map<String, Object> result = results.get(0);

        assertEquals("Alex Student", result.get("student"));
        assertNull(result.get("course"));
        assertNull(results.get(1).get("studentId"));
    }

    @Test
    void attendanceMappingHandlesNullRelatedIds() {
        Staff admin = admin();
        Attendance record = new Attendance();
        record.id = 40L;
        record.student = new Student();
        record.batch = new Batch();
        record.attendanceDate = LocalDate.now();
        record.status = AttendanceStatus.PRESENT;

        StaffRepository staff = mock(StaffRepository.class);
        AttendanceRepository attendance = mock(AttendanceRepository.class);
        when(staff.findById(admin.id)).thenReturn(Optional.of(admin));
        when(attendance.findAll()).thenReturn(List.of(record));

        InstituteService service = service(staff, mock(StudentRepository.class),
                mock(PaymentRepository.class), attendance);
        Map<String, Object> result = service.listAttendance(admin.id, null, null, null, null).get(0);

        assertNull(result.get("studentId"));
        assertNull(result.get("batchId"));
        assertTrue(service.listAttendance(admin.id, 99L, 99L, null, null).isEmpty());
    }

    private static Staff admin() {
        Staff admin = new Staff();
        admin.id = 1L;
        admin.role = Role.ADMIN;
        return admin;
    }

    private static InstituteService service(StaffRepository staff, StudentRepository students,
                                           PaymentRepository payments) {
        return service(staff, students, payments, mock(AttendanceRepository.class));
    }

    private static InstituteService service(StaffRepository staff, StudentRepository students,
                                           PaymentRepository payments, AttendanceRepository attendance) {
        return new InstituteService(staff, mock(CourseRepository.class), mock(BatchRepository.class),
                mock(EnquiryRepository.class), students, attendance, payments,
                mock(InstituteSettingsRepository.class));
    }
}
