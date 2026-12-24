package com.orgflow.orgflow.service;

import com.orgflow.orgflow.dto.ApiDtos;
import com.orgflow.orgflow.entity.*;
import com.orgflow.orgflow.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;

@Service
public class InstituteService {
    private final StaffRepository staff;
    private final CourseRepository courses;
    private final BatchRepository batches;
    private final EnquiryRepository enquiries;
    private final StudentRepository students;
    private final AttendanceRepository attendance;
    private final PaymentRepository payments;
    private final InstituteSettingsRepository settings;

    public InstituteService(StaffRepository staff, CourseRepository courses, BatchRepository batches,
                            EnquiryRepository enquiries, StudentRepository students,
                            AttendanceRepository attendance, PaymentRepository payments,
                            InstituteSettingsRepository settings) {
        this.staff = staff;
        this.courses = courses;
        this.batches = batches;
        this.enquiries = enquiries;
        this.students = students;
        this.attendance = attendance;
        this.payments = payments;
        this.settings = settings;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard(Long actorId) {
        Staff actor = requireStaff(actorId);
        List<Student> visibleStudents = visibleStudents(actor);
        LocalDate today = LocalDate.now();
        LocalDateTime monthStart = today.withDayOfMonth(1).atStartOfDay();
        LocalDateTime monthEnd = today.plusDays(1).atStartOfDay();
        BigDecimal outstanding = visibleStudents.stream()
                .map(student -> payable(student).subtract(paid(student.id)))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        long newEnquiries = enquiries.countByStatus(EnquiryStatus.NEW);
        Map<String, Object> attendanceToday = attendanceCounts(visibleAttendance(actor, today));
        List<Map<String, Object>> monthlyCollections = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = YearMonth.from(today).minusMonths(offset);
            monthlyCollections.add(map("month", month.toString(),
                    "amount", payments.sumBetween(month.atDay(1).atStartOfDay(),
                            month.plusMonths(1).atDay(1).atStartOfDay())));
        }
        List<Map<String, Object>> courseDistribution = courses.findAll().stream()
                .map(course -> map("course", course.name,
                        "students", visibleStudents.stream()
                                .filter(student -> Objects.equals(course.id, courseIdOf(student.course))).count()))
                .toList();
        List<Map<String, Object>> admissionTrends = new ArrayList<>();
        List<Map<String, Object>> attendanceOverview = new ArrayList<>();
        for (int offset = 5; offset >= 0; offset--) {
            YearMonth month = YearMonth.from(today).minusMonths(offset);
            long admissions = visibleStudents.stream().filter(s -> s.admissionDate != null
                    && YearMonth.from(s.admissionDate).equals(month)).count();
            admissionTrends.add(map("month", month.toString(), "admissions", admissions));
        }
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate date = today.minusDays(offset);
            Map<String, Object> counts = attendanceCounts(visibleAttendance(actor, date));
            attendanceOverview.add(map("date", date.toString(), "present", counts.get("present"),
                    "absent", counts.get("absent"), "leave", counts.get("leave")));
        }
        List<Map<String, Object>> recentAdmissions = visibleStudents.stream()
                .sorted(Comparator.comparing((Student student) -> student.admissionDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(5).map(this::studentMap).toList();
        return map(
                "totalStudents", visibleStudents.size(),
                "activeStudents", visibleStudents.stream().filter(s -> s.status == StudentStatus.ACTIVE).count(),
                "newEnquiries", actor.role == Role.TEACHER ? 0 : newEnquiries,
                "totalStaff", actor.role == Role.ADMIN ? staff.countByActiveTrue() : null,
                "todayAttendance", attendanceToday,
                "todayCollection", actor.role == Role.TEACHER ? BigDecimal.ZERO
                        : payments.sumBetween(today.atStartOfDay(), monthEnd),
                "monthlyCollection", actor.role == Role.TEACHER ? BigDecimal.ZERO
                        : payments.sumBetween(monthStart, monthEnd),
                "outstandingFees", actor.role == Role.TEACHER ? BigDecimal.ZERO : outstanding,
                "monthlyCollections", actor.role == Role.TEACHER ? List.of() : monthlyCollections,
                "courseDistribution", courseDistribution,
                "admissionTrends", admissionTrends,
                "attendanceOverview", attendanceOverview,
                "recentEnquiries", actor.role == Role.TEACHER ? List.of() : enquiries.findTop10ByOrderByEnquiryDateDesc().stream()
                        .limit(5).map(this::enquiryMap).toList(),
                "recentAdmissions", recentAdmissions,
                "recentPayments", actor.role == Role.TEACHER ? List.of() : payments.findTop10ByOrderByPaidAtDesc().stream()
                        .limit(5).map(this::paymentMap).toList(),
                "recentAttendance", attendance.findByAttendanceDate(today).stream()
                        .filter(record -> actor.role != Role.TEACHER || isAssignedTo(record.batch, actor))
                        .limit(8).map(this::attendanceMap).toList());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listEnquiries(String search, EnquiryStatus status, Long courseId) {
        return enquiries.findAll().stream()
                .filter(e -> status == null || e.status == status)
                .filter(e -> courseId == null || Objects.equals(courseId, courseIdOf(e.interestedCourse)))
                .filter(e -> blank(search) || (e.fullName + " " + e.mobile).toLowerCase(Locale.ROOT)
                        .contains(search.toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing((Enquiry e) -> e.enquiryDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::enquiryMap).toList();
    }

    @Transactional
    public Map<String, Object> saveEnquiry(Long id, ApiDtos.EnquiryRequest request) {
        Enquiry enquiry = id == null ? new Enquiry() : require(enquiries.findById(id), "Enquiry");
        enquiry.fullName = request.fullName().trim();
        enquiry.mobile = request.mobile().trim();
        enquiry.email = request.email();
        enquiry.interestedCourse = request.interestedCourseId() == null ? null : requireCourse(request.interestedCourseId());
        enquiry.source = request.source();
        enquiry.enquiryDate = request.enquiryDate() == null ? LocalDate.now() : request.enquiryDate();
        enquiry.followUpDate = request.followUpDate();
        enquiry.assignedEmployee = request.assignedEmployeeId() == null ? null : requireStaff(request.assignedEmployeeId());
        enquiry.notes = request.notes();
        if (request.status() != null) enquiry.status = request.status();
        return enquiryMap(enquiries.save(enquiry));
    }

    @Transactional
    public void deleteEnquiry(Long id) {
        Enquiry enquiry = require(enquiries.findById(id), "Enquiry");
        if (enquiry.status == EnquiryStatus.ADMITTED) {
            throw conflict("An admitted enquiry cannot be deleted.");
        }
        enquiries.delete(enquiry);
    }

    @Transactional
    public Map<String, Object> convertEnquiry(Long id, ApiDtos.AdmissionRequest request) {
        Enquiry enquiry = require(enquiries.findById(id), "Enquiry");
        if (enquiry.status == EnquiryStatus.ADMITTED) throw conflict("This enquiry was already admitted.");
        Course course = requireCourse(request.courseId());
        Batch batch = requireBatch(request.batchId());
        if (!Objects.equals(courseIdOf(batch.course), course.id)) {
            throw badRequest("The selected batch does not belong to this course.");
        }
        Student student = new Student();
        student.admissionNumber = admissionNumber();
        student.fullName = enquiry.fullName;
        student.mobile = enquiry.mobile;
        student.email = enquiry.email;
        student.course = course;
        student.batch = batch;
        student.admissionDate = LocalDate.now();
        student.totalFee = request.totalFee() == null ? amountOrZero(course.defaultFee) : request.totalFee();
        student.discount = request.discount() == null ? BigDecimal.ZERO : request.discount();
        if (student.discount.compareTo(student.totalFee) > 0) throw badRequest("Discount cannot exceed the course fee.");
        Student saved = students.save(student);
        enquiry.status = EnquiryStatus.ADMITTED;
        enquiry.convertedStudentId = saved.id;
        enquiries.save(enquiry);
        return studentMap(saved);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listStudents(Long actorId, String search, Long courseId, Long batchId,
                                                   StudentStatus status) {
        Staff actor = requireStaff(actorId);
        return visibleStudents(actor).stream()
                .filter(s -> courseId == null || Objects.equals(courseId, courseIdOf(s.course)))
                .filter(s -> batchId == null || Objects.equals(batchId, batchIdOf(s.batch)))
                .filter(s -> status == null || s.status == status)
                .filter(s -> blank(search) || (s.fullName + " " + s.mobile + " " + s.admissionNumber)
                        .toLowerCase(Locale.ROOT).contains(search.toLowerCase(Locale.ROOT)))
                .sorted(Comparator.comparing((Student student) -> student.fullName,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(this::studentMap).toList();
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStudent(Long actorId, Long id) {
        Student student = require(students.findById(id), "Student");
        Staff actor = requireStaff(actorId);
        if (actor.role == Role.TEACHER && !isAssignedTo(student.batch, actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Teachers can view only students in assigned batches.");
        }
        Map<String, Object> result = studentMap(student);
        result.put("payments", payments.findByStudentIdOrderByPaidAtDesc(id).stream().map(this::paymentMap).toList());
        result.put("attendanceHistory", attendance.findByStudentIdOrderByAttendanceDateDesc(id).stream()
                .map(this::attendanceMap).toList());
        List<Attendance> records = attendance.findByStudentIdOrderByAttendanceDateDesc(id);
        long present = records.stream().filter(a -> a.status == AttendanceStatus.PRESENT).count();
        result.put("attendancePercentage", records.isEmpty() ? BigDecimal.ZERO :
                BigDecimal.valueOf(present * 100.0 / records.size()).setScale(1, RoundingMode.HALF_UP));
        return result;
    }

    @Transactional
    public Map<String, Object> saveStudent(Long id, ApiDtos.StudentRequest request) {
        Student student = id == null ? new Student() : require(students.findById(id), "Student");
        Course course = requireCourse(request.courseId());
        Batch batch = requireBatch(request.batchId());
        if (!Objects.equals(courseIdOf(batch.course), course.id)) {
            throw badRequest("The selected batch does not belong to this course.");
        }
        student.fullName = request.fullName().trim();
        student.mobile = request.mobile().trim();
        student.email = request.email();
        student.address = request.address();
        student.course = course;
        student.batch = batch;
        student.admissionDate = student.admissionDate == null ? LocalDate.now() : student.admissionDate;
        student.totalFee = request.totalFee() == null
                ? amountOrZero(course.defaultFee) : request.totalFee();
        student.discount = request.discount() == null ? BigDecimal.ZERO : request.discount();
        if (student.discount.compareTo(student.totalFee) > 0) throw badRequest("Discount cannot exceed the course fee.");
        if (student.admissionNumber == null) student.admissionNumber = admissionNumber();
        if (request.status() != null) student.status = request.status();
        return studentMap(students.save(student));
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student student = require(students.findById(id), "Student");
        if (payments.existsByStudentId(id) || attendance.existsByStudentId(id)) {
            throw conflict("Students with payment or attendance history cannot be deleted. Mark the student inactive instead.");
        }
        students.delete(student);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listCourses() {
        return courses.findAll().stream().sorted(Comparator.comparing((Course course) -> course.name,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(this::courseMap).toList();
    }

    @Transactional
    public Map<String, Object> saveCourse(Long id, ApiDtos.CourseRequest request) {
        Course course = id == null ? new Course() : requireCourse(id);
        course.name = request.name().trim();
        course.description = request.description();
        course.durationMonths = request.durationMonths();
        course.defaultFee = request.defaultFee();
        course.active = request.active();
        return courseMap(courses.save(course));
    }

    @Transactional
    public void deleteCourse(Long id) {
        Course course = requireCourse(id);
        if (batches.countByCourseId(id) > 0 || students.countByCourseId(id) > 0) {
            throw conflict("Courses with batches or enrolled students cannot be deleted.");
        }
        courses.delete(course);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listBatches(Long courseId, Long actorId) {
        Staff actor = requireStaff(actorId);
        List<Batch> result = actor.role == Role.TEACHER
                ? batches.findByAssignedTeacherId(actor.id)
                : courseId == null ? batches.findAll() : batches.findByCourseId(courseId);
        return result.stream().map(this::batchMap).toList();
    }

    @Transactional
    public Map<String, Object> saveBatch(Long id, ApiDtos.BatchRequest request) {
        if (request.endDate().isBefore(request.startDate())) throw badRequest("End date must be on or after the start date.");
        Batch batch = id == null ? new Batch() : requireBatch(id);
        batch.name = request.name().trim();
        batch.course = requireCourse(request.courseId());
        batch.assignedTeacher = request.teacherId() == null ? null : requireStaff(request.teacherId());
        if (batch.assignedTeacher != null && batch.assignedTeacher.role != Role.TEACHER) {
            throw badRequest("Only a teacher account can be assigned to a batch.");
        }
        batch.startDate = request.startDate();
        batch.endDate = request.endDate();
        batch.timing = request.timing();
        batch.active = request.active();
        return batchMap(batches.save(batch));
    }

    @Transactional
    public void deleteBatch(Long id) {
        requireBatch(id);
        if (students.countByBatchId(id) > 0) throw conflict("Batches with enrolled students cannot be deleted.");
        batches.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAttendance(Long actorId, Long batchId, Long studentId,
                                                    LocalDate from, LocalDate to) {
        Staff actor = requireStaff(actorId);
        List<Attendance> records = from != null && to != null
                ? attendance.findByAttendanceDateBetween(from, to)
                : attendance.findAll();
        return records.stream()
                .filter(a -> batchId == null || Objects.equals(batchId, batchIdOf(a.batch)))
                .filter(a -> studentId == null || Objects.equals(studentId, studentIdOf(a.student)))
                .filter(a -> actor.role != Role.TEACHER || isAssignedTo(a.batch, actor))
                .sorted(Comparator.comparing((Attendance a) -> a.attendanceDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::attendanceMap).toList();
    }

    @Transactional
    public List<Map<String, Object>> saveAttendance(Long actorId, ApiDtos.AttendanceRequest request) {
        Staff actor = requireStaff(actorId);
        Batch batch = requireBatch(request.batchId());
        ensureTeacherOwns(actor, batch);
        Set<Long> seen = new HashSet<>();
        List<Attendance> records = new ArrayList<>();
        for (ApiDtos.AttendanceEntryRequest entry : request.entries()) {
            if (!seen.add(entry.studentId())) throw badRequest("A student appears more than once in this attendance request.");
            Student student = require(students.findById(entry.studentId()), "Student");
            if (!Objects.equals(batchIdOf(student.batch), batch.id)) {
                throw badRequest("Every selected student must belong to the chosen batch.");
            }
            Attendance record = attendance.findByStudentIdAndAttendanceDate(student.id, request.date())
                    .orElseGet(Attendance::new);
            if (record.id != null && record.batch != null && !Objects.equals(batchIdOf(record.batch), batch.id)) {
                throw conflict("Attendance already exists for this student on the selected date in another batch.");
            }
            record.student = student;
            record.batch = batch;
            record.attendanceDate = request.date();
            record.status = entry.status();
            record.markedBy = actor;
            records.add(record);
        }
        return attendance.saveAll(records).stream().map(this::attendanceMap).toList();
    }

    @Transactional
    public Map<String, Object> updateAttendance(Long actorId, Long id, ApiDtos.AttendanceUpdateRequest request) {
        Staff actor = requireStaff(actorId);
        Attendance record = require(attendance.findById(id), "Attendance");
        ensureTeacherOwns(actor, record.batch);
        record.status = request.status();
        record.markedBy = actor;
        return attendanceMap(attendance.save(record));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> attendanceSummary(Long actorId, Long batchId, LocalDate date) {
        Staff actor = requireStaff(actorId);
        List<Attendance> records = batchId == null
                ? attendance.findByAttendanceDate(date)
                : attendance.findByBatchIdAndAttendanceDate(batchId, date);
        if (actor.role == Role.TEACHER) {
            records = records.stream().filter(a -> isAssignedTo(a.batch, actor)).toList();
        }
        return attendanceCounts(records);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listPayments(Long actorId, Long studentId) {
        Staff actor = requireStaff(actorId);
        List<Payment> result = studentId == null ? payments.findAll() : payments.findByStudentIdOrderByPaidAtDesc(studentId);
        if (actor.role == Role.TEACHER) {
            Set<Long> studentIds = visibleStudents(actor).stream().map(s -> s.id).collect(java.util.stream.Collectors.toSet());
            result = result.stream().filter(p -> studentIds.contains(studentIdOf(p.student))).toList();
        }
        return result.stream().sorted(Comparator.comparing((Payment p) -> p.paidAt,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::paymentMap).toList();
    }

    @Transactional
    public Map<String, Object> createPayment(Long actorId, ApiDtos.PaymentRequest request) {
        Staff actor = requireStaff(actorId);
        Student student = require(students.findById(request.studentId()), "Student");
        BigDecimal remaining = payable(student).subtract(paid(student.id));
        if (request.amount().compareTo(BigDecimal.ZERO) <= 0) throw badRequest("Payment must be greater than zero.");
        if (request.amount().compareTo(remaining) > 0) throw badRequest("Payment cannot exceed the outstanding balance.");
        Payment payment = new Payment();
        payment.student = student;
        payment.amount = request.amount().setScale(2, RoundingMode.HALF_UP);
        payment.method = request.method();
        payment.transactionReference = request.transactionReference();
        payment.paidAt = LocalDateTime.now();
        payment.recordedBy = actor;
        payment.receiptNumber = "INS-RCPT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT);
        return paymentMap(payments.save(payment));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPayment(Long actorId, Long id) {
        Payment payment = require(payments.findById(id), "Payment");
        Staff actor = requireStaff(actorId);
        if (actor.role == Role.TEACHER && !isAssignedTo(payment.student == null ? null : payment.student.batch, actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Teachers cannot access fee records.");
        }
        return paymentMap(payment);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getReceipt(Long id) {
        Payment payment = require(payments.findById(id), "Payment");
        Map<String, Object> result = new LinkedHashMap<>(paymentMap(payment));
        result.put("settings", getSettings());
        result.put("totalFee", payment.student == null ? null : payment.student.totalFee);
        result.put("discount", payment.student == null ? null : payment.student.discount);
        result.put("amountPaid", paid(studentIdOf(payment.student)));
        return result;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listStaff() {
        return staff.findAll().stream()
                .sorted(Comparator.comparing((Staff member) -> member.fullName,
                        Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .map(this::staffMap).toList();
    }

    @Transactional
    public Map<String, Object> saveStaff(Long id, ApiDtos.StaffRequest request, String encodedPassword) {
        Staff member = id == null ? new Staff() : requireStaff(id);
        if (id == null && (request.password() == null || request.password().isBlank())) {
            throw badRequest("A password is required for a new staff account.");
        }
        member.username = request.username().trim();
        if (encodedPassword != null) member.passwordHash = encodedPassword;
        member.fullName = request.fullName().trim();
        member.employeeId = request.employeeId().trim();
        member.mobile = request.mobile().trim();
        member.email = request.email();
        member.designation = request.designation().trim();
        member.role = request.role();
        member.joiningDate = request.joiningDate();
        member.active = request.active();
        return staffMap(staff.save(member));
    }

    @Transactional
    public void deleteStaff(Long id) {
        Staff member = requireStaff(id);
        if (member.role == Role.ADMIN && staff.findAll().stream().filter(s -> s.role == Role.ADMIN && s.active).count() <= 1) {
            throw conflict("The last active administrator cannot be deactivated.");
        }
        member.active = false;
        staff.save(member);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getSettings() {
        InstituteSettings item = settings.findById(1L).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Institute settings not found."));
        return settingsMap(item);
    }

    @Transactional
    public Map<String, Object> updateSettings(ApiDtos.SettingsRequest request) {
        InstituteSettings item = settings.findById(1L).orElseGet(InstituteSettings::new);
        item.id = 1L;
        item.instituteName = request.instituteName().trim();
        item.address = request.address();
        item.contactNumber = request.contactNumber();
        item.email = request.email();
        item.currency = request.currency().trim();
        item.receiptFooter = request.receiptFooter();
        return settingsMap(settings.save(item));
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> pendingFees() {
        return students.findAll().stream()
                .map(this::studentMap)
                .filter(s -> ((BigDecimal) s.get("pendingAmount")).signum() > 0)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> collectionReport(LocalDate from, LocalDate to) {
        LocalDate start = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        return payments.findByPaidAtBetweenOrderByPaidAtDesc(start.atStartOfDay(), end.plusDays(1).atStartOfDay())
                .stream().map(this::paymentMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> studentReport(Long courseId, Long batchId) {
        return students.findAll().stream()
                .filter(s -> courseId == null || Objects.equals(courseId, courseIdOf(s.course)))
                .filter(s -> batchId == null || Objects.equals(batchId, batchIdOf(s.batch)))
                .map(this::studentMap).toList();
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> attendanceReport(Long actorId, LocalDate from, LocalDate to, Long batchId) {
        Staff actor = requireStaff(actorId);
        LocalDate start = from == null ? LocalDate.now().minusDays(30) : from;
        LocalDate end = to == null ? LocalDate.now() : to;
        return attendance.findByAttendanceDateBetween(start, end).stream()
                .filter(a -> batchId == null || Objects.equals(batchId, batchIdOf(a.batch)))
                .filter(a -> actor.role != Role.TEACHER || isAssignedTo(a.batch, actor))
                .map(this::attendanceMap).toList();
    }

    private List<Student> visibleStudents(Staff actor) {
        return actor.role == Role.TEACHER
                ? batches.findByAssignedTeacherId(actor.id).stream().flatMap(b -> students.findByBatchId(b.id).stream()).toList()
                : students.findAll();
    }

    private List<Attendance> visibleAttendance(Staff actor, LocalDate date) {
        List<Attendance> records = attendance.findByAttendanceDate(date);
        return actor.role == Role.TEACHER
                ? records.stream().filter(a -> isAssignedTo(a.batch, actor)).toList()
                : records;
    }

    private BigDecimal paid(Long studentId) {
        if (studentId == null) return BigDecimal.ZERO;
        BigDecimal amount = payments.sumByStudentId(studentId);
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private BigDecimal payable(Student student) {
        if (student == null) return BigDecimal.ZERO;
        return FeeMath.netPayable(student.totalFee, student.discount);
    }

    private static Long courseIdOf(Course course) {
        return course == null ? null : course.id;
    }

    private static Long batchIdOf(Batch batch) {
        return batch == null ? null : batch.id;
    }

    private static Long studentIdOf(Student student) {
        return student == null ? null : student.id;
    }

    private static boolean isAssignedTo(Batch batch, Staff actor) {
        return batch != null && batch.assignedTeacher != null
                && Objects.equals(batch.assignedTeacher.id, actor == null ? null : actor.id);
    }

    private static BigDecimal amountOrZero(BigDecimal amount) {
        return amount == null ? BigDecimal.ZERO : amount;
    }

    private String admissionNumber() {
        return "INS-" + LocalDate.now().getYear() + "-" + String.format("%05d", students.count() + 1);
    }

    private void ensureTeacherOwns(Staff actor, Batch batch) {
        if (actor.role == Role.TEACHER && !isAssignedTo(batch, actor)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Teachers can access only their assigned batches.");
        }
    }

    private Staff requireStaff(Long id) {
        return require(staff.findById(id), "Staff member");
    }

    private Course requireCourse(Long id) {
        return require(courses.findById(id), "Course");
    }

    private Batch requireBatch(Long id) {
        return require(batches.findById(id), "Batch");
    }

    private static <T> T require(Optional<T> value, String label) {
        return value.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, label + " not found."));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }

    private Map<String, Object> enquiryMap(Enquiry e) {
        return map("id", e.id, "fullName", e.fullName, "mobile", e.mobile, "email", e.email,
                "courseId", e.interestedCourse == null ? null : e.interestedCourse.id,
                "course", e.interestedCourse == null ? null : e.interestedCourse.name,
                "source", e.source, "enquiryDate", e.enquiryDate, "followUpDate", e.followUpDate,
                "assignedEmployeeId", e.assignedEmployee == null ? null : e.assignedEmployee.id,
                "assignedEmployee", e.assignedEmployee == null ? null : e.assignedEmployee.fullName,
                "notes", e.notes, "status", e.status, "convertedStudentId", e.convertedStudentId);
    }

    private Map<String, Object> studentMap(Student s) {
        BigDecimal paidAmount = paid(s.id);
        Course course = s.course;
        Batch batch = s.batch;
        return map("id", s.id, "admissionNumber", s.admissionNumber, "fullName", s.fullName,
                "mobile", s.mobile, "email", s.email, "address", s.address, "admissionDate", s.admissionDate,
                "courseId", courseIdOf(course), "course", course == null ? null : course.name,
                "batchId", batchIdOf(batch), "batch", batch == null ? null : batch.name,
                "totalFee", s.totalFee, "discount", s.discount, "netPayable", payable(s),
                "amountPaid", paidAmount, "pendingAmount", payable(s).subtract(paidAmount), "status", s.status);
    }

    private Map<String, Object> courseMap(Course c) {
        return map("id", c.id, "name", c.name, "description", c.description, "durationMonths", c.durationMonths,
                "defaultFee", c.defaultFee, "active", c.active, "studentCount", students.countByCourseId(c.id));
    }

    private Map<String, Object> batchMap(Batch b) {
        return map("id", b.id, "name", b.name, "courseId", courseIdOf(b.course),
                "course", b.course == null ? null : b.course.name,
                "teacherId", b.assignedTeacher == null ? null : b.assignedTeacher.id,
                "teacher", b.assignedTeacher == null ? null : b.assignedTeacher.fullName,
                "startDate", b.startDate, "endDate", b.endDate, "timing", b.timing, "active", b.active,
                "studentCount", students.countByBatchId(b.id));
    }

    private Map<String, Object> attendanceMap(Attendance a) {
        return map("id", a.id, "studentId", studentIdOf(a.student),
                "student", a.student == null ? null : a.student.fullName,
                "admissionNumber", a.student == null ? null : a.student.admissionNumber,
                "batchId", batchIdOf(a.batch), "batch", a.batch == null ? null : a.batch.name,
                "date", a.attendanceDate, "status", a.status,
                "markedBy", a.markedBy == null ? null : a.markedBy.fullName);
    }

    private Map<String, Object> paymentMap(Payment p) {
        Student student = p.student;
        BigDecimal balance = payable(student).subtract(paid(studentIdOf(student)));
        Course course = student == null ? null : student.course;
        return map("id", p.id, "receiptNumber", p.receiptNumber, "studentId", studentIdOf(student),
                "student", student == null ? null : student.fullName,
                "admissionNumber", student == null ? null : student.admissionNumber,
                "course", course == null ? null : course.name, "amount", p.amount, "method", p.method,
                "transactionReference", p.transactionReference, "paidAt", p.paidAt,
                "remainingBalance", balance, "recordedBy", p.recordedBy == null ? null : p.recordedBy.fullName);
    }

    private Map<String, Object> staffMap(Staff s) {
        return map("id", s.id, "username", s.username, "fullName", s.fullName, "employeeId", s.employeeId,
                "mobile", s.mobile, "email", s.email, "designation", s.designation, "role", s.role,
                "joiningDate", s.joiningDate, "active", s.active);
    }

    private Map<String, Object> settingsMap(InstituteSettings s) {
        return map("id", s.id, "instituteName", s.instituteName, "address", s.address,
                "contactNumber", s.contactNumber, "email", s.email, "currency", s.currency,
                "receiptFooter", s.receiptFooter);
    }

    private Map<String, Object> attendanceCounts(List<Attendance> records) {
        long present = records.stream().filter(a -> a.status == AttendanceStatus.PRESENT).count();
        long absent = records.stream().filter(a -> a.status == AttendanceStatus.ABSENT).count();
        long leave = records.stream().filter(a -> a.status == AttendanceStatus.LEAVE).count();
        long total = records.size();
        return map("total", total, "present", present, "absent", absent, "leave", leave,
                "percentage", total == 0 ? BigDecimal.ZERO :
                        BigDecimal.valueOf(present * 100.0 / total).setScale(1, RoundingMode.HALF_UP));
    }

    private static Map<String, Object> map(Object... values) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < values.length; i += 2) result.put((String) values[i], values[i + 1]);
        return result;
    }
}
