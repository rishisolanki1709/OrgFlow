package com.orgflow.orgflow.controller;

import com.orgflow.orgflow.dto.ApiDtos;
import com.orgflow.orgflow.entity.EnquiryStatus;
import com.orgflow.orgflow.entity.StudentStatus;
import com.orgflow.orgflow.repository.StaffRepository;
import com.orgflow.orgflow.service.InstituteService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class InstituteController {
    private final InstituteService institute;
    private final StaffRepository staff;

    public InstituteController(InstituteService institute, StaffRepository staff) {
        this.institute = institute;
        this.staff = staff;
    }

    @GetMapping("/dashboard/summary")
    public Map<String, Object> dashboard(@AuthenticationPrincipal UserDetails user) {
        return institute.dashboard(actorId(user));
    }

    @GetMapping("/enquiries")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<Map<String, Object>> enquiries(@RequestParam(required = false) String search,
                                                @RequestParam(required = false) EnquiryStatus status,
                                                @RequestParam(required = false) Long courseId) {
        return institute.listEnquiries(search, status, courseId);
    }

    @PostMapping("/enquiries")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<Map<String, Object>> createEnquiry(@Valid @RequestBody ApiDtos.EnquiryRequest request) {
        return ResponseEntity.status(201).body(institute.saveEnquiry(null, request));
    }

    @GetMapping("/enquiries/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public Map<String, Object> enquiry(@PathVariable Long id) {
        return institute.listEnquiries(null, null, null).stream()
                .filter(item -> id.equals(item.get("id"))).findFirst()
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Enquiry not found."));
    }

    @PutMapping("/enquiries/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public Map<String, Object> updateEnquiry(@PathVariable Long id,
                                              @Valid @RequestBody ApiDtos.EnquiryRequest request) {
        return institute.saveEnquiry(id, request);
    }

    @DeleteMapping("/enquiries/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<Void> deleteEnquiry(@PathVariable Long id) {
        institute.deleteEnquiry(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/enquiries/{id}/convert")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<Map<String, Object>> convertEnquiry(@PathVariable Long id,
                                                               @Valid @RequestBody ApiDtos.AdmissionRequest request) {
        return ResponseEntity.status(201).body(institute.convertEnquiry(id, request));
    }

    @GetMapping("/students")
    public List<Map<String, Object>> students(@AuthenticationPrincipal UserDetails user,
                                               @RequestParam(required = false) String search,
                                               @RequestParam(required = false) Long courseId,
                                               @RequestParam(required = false) Long batchId,
                                               @RequestParam(required = false) StudentStatus status) {
        return institute.listStudents(actorId(user), search, courseId, batchId, status);
    }

    @PostMapping("/students")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<Map<String, Object>> createStudent(@Valid @RequestBody ApiDtos.StudentRequest request) {
        return ResponseEntity.status(201).body(institute.saveStudent(null, request));
    }

    @GetMapping("/students/{id}")
    public Map<String, Object> student(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        return institute.getStudent(actorId(user), id);
    }

    @PutMapping("/students/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public Map<String, Object> updateStudent(@PathVariable Long id,
                                              @Valid @RequestBody ApiDtos.StudentRequest request) {
        return institute.saveStudent(id, request);
    }

    @DeleteMapping("/students/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<Void> deleteStudent(@PathVariable Long id) {
        institute.deleteStudent(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/courses")
    public List<Map<String, Object>> courses() {
        return institute.listCourses();
    }

    @PostMapping("/courses")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createCourse(@Valid @RequestBody ApiDtos.CourseRequest request) {
        return ResponseEntity.status(201).body(institute.saveCourse(null, request));
    }

    @PutMapping("/courses/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateCourse(@PathVariable Long id,
                                             @Valid @RequestBody ApiDtos.CourseRequest request) {
        return institute.saveCourse(id, request);
    }

    @DeleteMapping("/courses/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteCourse(@PathVariable Long id) {
        institute.deleteCourse(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/batches")
    public List<Map<String, Object>> batches(@AuthenticationPrincipal UserDetails user,
                                              @RequestParam(required = false) Long courseId) {
        return institute.listBatches(courseId, actorId(user));
    }

    @PostMapping("/batches")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createBatch(@Valid @RequestBody ApiDtos.BatchRequest request) {
        return ResponseEntity.status(201).body(institute.saveBatch(null, request));
    }

    @PutMapping("/batches/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateBatch(@PathVariable Long id,
                                            @Valid @RequestBody ApiDtos.BatchRequest request) {
        return institute.saveBatch(id, request);
    }

    @DeleteMapping("/batches/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteBatch(@PathVariable Long id) {
        institute.deleteBatch(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/attendance")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Map<String, Object>> attendance(@AuthenticationPrincipal UserDetails user,
                                                 @RequestParam(required = false) Long batchId,
                                                 @RequestParam(required = false) Long studentId,
                                                 @RequestParam(required = false) LocalDate from,
                                                 @RequestParam(required = false) LocalDate to) {
        return institute.listAttendance(actorId(user), batchId, studentId, from, to);
    }

    @PostMapping("/attendance")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Map<String, Object>> saveAttendance(@AuthenticationPrincipal UserDetails user,
                                                     @Valid @RequestBody ApiDtos.AttendanceRequest request) {
        return institute.saveAttendance(actorId(user), request);
    }

    @PutMapping("/attendance/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Map<String, Object> updateAttendance(@AuthenticationPrincipal UserDetails user, @PathVariable Long id,
                                                 @Valid @RequestBody ApiDtos.AttendanceUpdateRequest request) {
        return institute.updateAttendance(actorId(user), id, request);
    }

    @GetMapping("/attendance/summary")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public Map<String, Object> attendanceSummary(@AuthenticationPrincipal UserDetails user,
                                                  @RequestParam(required = false) Long batchId,
                                                  @RequestParam(required = false) LocalDate date) {
        return institute.attendanceSummary(actorId(user), batchId, date == null ? LocalDate.now() : date);
    }

    @GetMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<Map<String, Object>> payments(@AuthenticationPrincipal UserDetails user,
                                               @RequestParam(required = false) Long studentId) {
        return institute.listPayments(actorId(user), studentId);
    }

    @PostMapping("/payments")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<Map<String, Object>> createPayment(@AuthenticationPrincipal UserDetails user,
                                                              @Valid @RequestBody ApiDtos.PaymentRequest request) {
        return ResponseEntity.status(201).body(institute.createPayment(actorId(user), request));
    }

    @GetMapping("/payments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public Map<String, Object> payment(@AuthenticationPrincipal UserDetails user, @PathVariable Long id) {
        return institute.getPayment(actorId(user), id);
    }

    @GetMapping("/payments/{id}/receipt")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public Map<String, Object> receipt(@PathVariable Long id) {
        return institute.getReceipt(id);
    }

    @GetMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public List<Map<String, Object>> staff() {
        return institute.listStaff();
    }

    @PostMapping("/staff")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> createStaff(@Valid @RequestBody ApiDtos.StaffRequest request,
                                                            org.springframework.security.crypto.password.PasswordEncoder encoder) {
        return ResponseEntity.status(201).body(institute.saveStaff(null, request,
                request.password() == null ? null : encoder.encode(request.password())));
    }

    @PutMapping("/staff/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateStaff(@PathVariable Long id, @Valid @RequestBody ApiDtos.StaffRequest request,
                                            org.springframework.security.crypto.password.PasswordEncoder encoder) {
        return institute.saveStaff(id, request,
                request.password() == null || request.password().isBlank() ? null : encoder.encode(request.password()));
    }

    @DeleteMapping("/staff/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateStaff(@PathVariable Long id) {
        institute.deleteStaff(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/reports/collections")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<Map<String, Object>> collections(@RequestParam(required = false) LocalDate from,
                                                  @RequestParam(required = false) LocalDate to) {
        return institute.collectionReport(from, to);
    }

    @GetMapping("/reports/collections/export")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<String> exportCollections(@RequestParam(required = false) LocalDate from,
                                                     @RequestParam(required = false) LocalDate to) {
        List<Map<String, Object>> rows = institute.collectionReport(from, to);
        return csvResponse(rows, "collections.csv", "receiptNumber", "student", "amount", "method", "paidAt");
    }

    @GetMapping("/reports/attendance")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public List<Map<String, Object>> attendanceReport(@AuthenticationPrincipal UserDetails user,
                                                       @RequestParam(required = false) LocalDate from,
                                                       @RequestParam(required = false) LocalDate to,
                                                       @RequestParam(required = false) Long batchId) {
        return institute.attendanceReport(actorId(user), from, to, batchId);
    }

    @GetMapping("/reports/attendance/export")
    @PreAuthorize("hasAnyRole('ADMIN','TEACHER')")
    public ResponseEntity<String> exportAttendance(@AuthenticationPrincipal UserDetails user,
                                                    @RequestParam(required = false) LocalDate from,
                                                    @RequestParam(required = false) LocalDate to,
                                                    @RequestParam(required = false) Long batchId) {
        return csvResponse(institute.attendanceReport(actorId(user), from, to, batchId), "attendance.csv",
                "date", "student", "batch", "status", "markedBy");
    }

    @GetMapping("/reports/students")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<Map<String, Object>> studentReport(@RequestParam(required = false) Long courseId,
                                                    @RequestParam(required = false) Long batchId) {
        return institute.studentReport(courseId, batchId);
    }

    @GetMapping("/reports/students/export")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<String> exportStudents(@RequestParam(required = false) Long courseId,
                                                  @RequestParam(required = false) Long batchId) {
        return csvResponse(institute.studentReport(courseId, batchId), "students.csv",
                "admissionNumber", "fullName", "course", "batch", "admissionDate", "status");
    }

    @GetMapping("/reports/pending-fees")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public List<Map<String, Object>> pendingFees() {
        return institute.pendingFees();
    }

    @GetMapping("/reports/pending-fees/export")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    public ResponseEntity<String> exportPendingFees() {
        return csvResponse(institute.pendingFees(), "pending-fees.csv",
                "admissionNumber", "fullName", "course", "netPayable", "amountPaid", "pendingAmount");
    }

    @GetMapping("/settings")
    public Map<String, Object> settings() {
        return institute.getSettings();
    }

    @PutMapping("/settings")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> updateSettings(@Valid @RequestBody ApiDtos.SettingsRequest request) {
        return institute.updateSettings(request);
    }

    private Long actorId(UserDetails user) {
        return staff.findByUsername(user.getUsername())
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.UNAUTHORIZED, "Session user no longer exists.")).id;
    }

    private static String csv(Object value) {
        String text = value == null ? "" : value.toString();
        return "\"" + text.replace("\"", "\"\"") + "\"";
    }

    private static ResponseEntity<String> csvResponse(List<Map<String, Object>> rows, String fileName, String... columns) {
        StringBuilder body = new StringBuilder();
        for (int index = 0; index < columns.length; index++) {
            if (index > 0) body.append(',');
            body.append(csv(columns[index]));
        }
        body.append('\n');
        rows.forEach(row -> {
            for (int index = 0; index < columns.length; index++) {
                if (index > 0) body.append(',');
                body.append(csv(row.get(columns[index])));
            }
            body.append('\n');
        });
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + fileName)
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(body.toString());
    }
}
