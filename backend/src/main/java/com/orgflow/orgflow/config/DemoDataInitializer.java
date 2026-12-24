package com.orgflow.orgflow.config;

import com.orgflow.orgflow.entity.Attendance;
import com.orgflow.orgflow.entity.AttendanceStatus;
import com.orgflow.orgflow.entity.Batch;
import com.orgflow.orgflow.entity.Course;
import com.orgflow.orgflow.entity.Enquiry;
import com.orgflow.orgflow.entity.EnquiryStatus;
import com.orgflow.orgflow.entity.InstituteSettings;
import com.orgflow.orgflow.entity.Payment;
import com.orgflow.orgflow.entity.PaymentMethod;
import com.orgflow.orgflow.entity.Role;
import com.orgflow.orgflow.entity.Staff;
import com.orgflow.orgflow.entity.Student;
import com.orgflow.orgflow.entity.StudentStatus;
import com.orgflow.orgflow.repository.AttendanceRepository;
import com.orgflow.orgflow.repository.BatchRepository;
import com.orgflow.orgflow.repository.CourseRepository;
import com.orgflow.orgflow.repository.EnquiryRepository;
import com.orgflow.orgflow.repository.InstituteSettingsRepository;
import com.orgflow.orgflow.repository.PaymentRepository;
import com.orgflow.orgflow.repository.StaffRepository;
import com.orgflow.orgflow.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Component
public class DemoDataInitializer implements CommandLineRunner {
    private final StaffRepository staffRepository;
    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;
    private final EnquiryRepository enquiryRepository;
    private final StudentRepository studentRepository;
    private final AttendanceRepository attendanceRepository;
    private final PaymentRepository paymentRepository;
    private final InstituteSettingsRepository settingsRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminPassword;
    private final String receptionistPassword;
    private final String teacherPassword;
    private final String instituteName;

    public DemoDataInitializer(
            StaffRepository staffRepository,
            CourseRepository courseRepository,
            BatchRepository batchRepository,
            EnquiryRepository enquiryRepository,
            StudentRepository studentRepository,
            AttendanceRepository attendanceRepository,
            PaymentRepository paymentRepository,
            InstituteSettingsRepository settingsRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.demo.admin.password}") String adminPassword,
            @Value("${app.demo.receptionist.password}") String receptionistPassword,
            @Value("${app.demo.teacher.password}") String teacherPassword,
            @Value("${app.institute.name}") String instituteName
    ) {
        this.staffRepository = staffRepository;
        this.courseRepository = courseRepository;
        this.batchRepository = batchRepository;
        this.enquiryRepository = enquiryRepository;
        this.studentRepository = studentRepository;
        this.attendanceRepository = attendanceRepository;
        this.paymentRepository = paymentRepository;
        this.settingsRepository = settingsRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminPassword = adminPassword;
        this.receptionistPassword = receptionistPassword;
        this.teacherPassword = teacherPassword;
        this.instituteName = instituteName;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Staff admin = ensureStaff("admin", "EMP-ADMIN", "Aarav Mehta", Role.ADMIN, adminPassword);
        Staff receptionist = ensureStaff("receptionist", "EMP-RECEPTION", "Riya Shah",
                Role.RECEPTIONIST, receptionistPassword);
        Staff teacher = ensureStaff("teacher", "EMP-TEACHER", "Kabir Rao", Role.TEACHER, teacherPassword);

        if (settingsRepository.findById(1L).isEmpty()) {
            InstituteSettings settings = new InstituteSettings();
            settings.id = 1L;
            settings.instituteName = instituteName;
            settings.address = "24 Learning Avenue, Ahmedabad";
            settings.contactNumber = "+91 79 4000 1200";
            settings.email = "hello@orgflow.demo";
            settings.currency = "INR";
            settings.receiptFooter = "Thank you for learning with us.";
            settingsRepository.save(settings);
        }

        if (courseRepository.count() > 0 || studentRepository.count() > 0) {
            return;
        }

        List<Course> courses = createCourses();
        List<Batch> batches = createBatches(courses, teacher);
        List<Student> students = createStudents(courses, batches);
        createEnquiries(courses, receptionist);
        createPayments(students, receptionist);
        createAttendance(students, batches, teacher);
        staffRepository.flush();
        admin.active = true;
    }

    private Staff ensureStaff(String username, String employeeId, String fullName, Role role, String password) {
        return staffRepository.findByUsername(username).orElseGet(() -> {
            Staff staff = new Staff();
            staff.username = username;
            staff.passwordHash = passwordEncoder.encode(password);
            staff.fullName = fullName;
            staff.employeeId = employeeId;
            staff.email = username + "@orgflow.demo";
            staff.mobile = "+91 90000 " + switch (role) {
                case ADMIN -> "10001";
                case RECEPTIONIST -> "10002";
                case TEACHER -> "10003";
            };
            staff.designation = role.name();
            staff.role = role;
            staff.joiningDate = LocalDate.now().minusYears(2);
            staff.active = true;
            return staffRepository.save(staff);
        });
    }

    private List<Course> createCourses() {
        List<Course> courses = new ArrayList<>();
        courses.add(course("Mathematics Foundation", "Concept-led maths coaching for grades 9–10.", 10, "24000"));
        courses.add(course("JEE Chemistry", "Structured chemistry preparation for JEE aspirants.", 12, "42000"));
        courses.add(course("Full Stack Development", "Modern web development from fundamentals to deployment.", 8, "36000"));
        courses.add(course("Python & Data Science", "Python programming, analytics, and applied machine learning.", 6, "30000"));
        return courseRepository.saveAll(courses);
    }

    private Course course(String name, String description, int duration, String fee) {
        Course course = new Course();
        course.name = name;
        course.description = description;
        course.durationMonths = duration;
        course.defaultFee = new BigDecimal(fee);
        course.active = true;
        return course;
    }

    private List<Batch> createBatches(List<Course> courses, Staff teacher) {
        String[] names = {"Morning", "Evening", "Weekend", "Advanced", "Foundation"};
        String[] timings = {"08:00–10:00", "16:00–18:00", "10:00–13:00", "18:00–20:00", "14:00–16:00"};
        List<Batch> batches = new ArrayList<>();
        for (int index = 0; index < names.length; index++) {
            Batch batch = new Batch();
            batch.name = names[index];
            batch.course = courses.get(index % courses.size());
            batch.assignedTeacher = teacher;
            batch.startDate = LocalDate.now().minusMonths(2);
            batch.endDate = LocalDate.now().plusMonths(6);
            batch.timing = timings[index];
            batch.active = true;
            batches.add(batch);
        }
        return batchRepository.saveAll(batches);
    }

    private List<Student> createStudents(List<Course> courses, List<Batch> batches) {
        String[] firstNames = {"Ananya", "Vivaan", "Aadhya", "Arjun", "Diya", "Reyansh", "Myra",
                "Ishaan", "Sara", "Atharv", "Kiara", "Kabir", "Avni", "Dhruv", "Meera",
                "Rohan", "Tara", "Neil", "Saanvi", "Advik", "Nisha", "Krish", "Ira", "Yash", "Zoya"};
        List<Student> students = new ArrayList<>();
        for (int index = 0; index < firstNames.length; index++) {
            Batch batch = batches.get(index % batches.size());
            Course course = batch.course;
            Student student = new Student();
            student.admissionNumber = "INS-2026-%03d".formatted(index + 1);
            student.fullName = firstNames[index] + " " + new String[]{"Patel", "Shah", "Mehta", "Rao", "Desai"}[index % 5];
            student.mobile = "+91 98%08d".formatted(10000000 + index);
            student.email = "student%02d@institude.demo".formatted(index + 1);
            student.address = "Ahmedabad, Gujarat";
            student.course = course;
            student.batch = batch;
            student.admissionDate = LocalDate.now().minusDays(15L + index * 7L);
            student.totalFee = course.defaultFee;
            student.discount = index % 4 == 0 ? new BigDecimal("2000.00") : BigDecimal.ZERO;
            student.status = index == 24 ? StudentStatus.COMPLETED : StudentStatus.ACTIVE;
            students.add(student);
        }
        return studentRepository.saveAll(students);
    }

    private void createEnquiries(List<Course> courses, Staff receptionist) {
        String[] names = {"Ishita Kapoor", "Dev Malhotra", "Mira Joshi", "Rudra Nair", "Anika Bose",
                "Om Trivedi", "Pari Sethi", "Ayaan Kulkarni", "Tia Menon", "Veer Soni"};
        EnquiryStatus[] statuses = {EnquiryStatus.NEW, EnquiryStatus.CONTACTED, EnquiryStatus.FOLLOW_UP,
                EnquiryStatus.NEW, EnquiryStatus.NOT_INTERESTED, EnquiryStatus.CONTACTED, EnquiryStatus.NEW,
                EnquiryStatus.FOLLOW_UP, EnquiryStatus.NEW, EnquiryStatus.CONTACTED};
        for (int index = 0; index < names.length; index++) {
            Enquiry enquiry = new Enquiry();
            enquiry.fullName = names[index];
            enquiry.mobile = "+91 97%08d".formatted(11000000 + index);
            enquiry.email = "enquiry%02d@institude.demo".formatted(index + 1);
            enquiry.interestedCourse = courses.get(index % courses.size());
            enquiry.source = new String[]{"Website", "Referral", "Walk-in", "Social media"}[index % 4];
            enquiry.enquiryDate = LocalDate.now().minusDays(index + 1L);
            enquiry.followUpDate = LocalDate.now().plusDays(index % 3L + 1L);
            enquiry.assignedEmployee = receptionist;
            enquiry.notes = "Interested in the next available batch.";
            enquiry.status = statuses[index];
            enquiryRepository.save(enquiry);
        }
    }

    private void createPayments(List<Student> students, Staff receptionist) {
        int receiptSequence = 1;
        for (int index = 0; index < 18; index++) {
            Student student = students.get(index);
            BigDecimal payable = student.totalFee.subtract(student.discount);
            BigDecimal amount = index % 3 == 0 ? payable : payable.multiply(new BigDecimal("0.35"))
                    .setScale(2, java.math.RoundingMode.HALF_UP);
            Payment payment = new Payment();
            payment.receiptNumber = "INS-RCPT-%04d".formatted(receiptSequence++);
            payment.student = student;
            payment.amount = amount;
            payment.method = PaymentMethod.values()[index % PaymentMethod.values().length];
            payment.transactionReference = payment.method == PaymentMethod.CASH ? null : "TXN-DEMO-%04d".formatted(index + 1);
            payment.paidAt = LocalDateTime.now().minusDays(index * 2L).withHour(11).withMinute(30);
            payment.recordedBy = receptionist;
            paymentRepository.save(payment);
        }
    }

    private void createAttendance(List<Student> students, List<Batch> batches, Staff teacher) {
        for (int day = 1; day <= 7; day++) {
            LocalDate date = LocalDate.now().minusDays(day);
            for (int index = 0; index < students.size(); index++) {
                Student student = students.get(index);
                Attendance attendance = new Attendance();
                attendance.student = student;
                attendance.batch = student.batch;
                attendance.attendanceDate = date;
                attendance.status = index % 11 == 0 ? AttendanceStatus.ABSENT
                        : index % 13 == 0 ? AttendanceStatus.LEAVE : AttendanceStatus.PRESENT;
                attendance.markedBy = teacher;
                attendanceRepository.save(attendance);
            }
        }
    }
}
