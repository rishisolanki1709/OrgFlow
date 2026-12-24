package com.orgflow.orgflow.controller;

import com.orgflow.orgflow.dto.LoginRequest;
import com.orgflow.orgflow.dto.UserResponse;
import com.orgflow.orgflow.entity.Staff;
import com.orgflow.orgflow.repository.StaffRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final StaffRepository staffRepository;
    private final String adminPassword;
    private final String receptionistPassword;
    private final String teacherPassword;

    public AuthController(
            AuthenticationManager authenticationManager,
            StaffRepository staffRepository,
            @Value("${app.demo.admin.password}") String adminPassword,
            @Value("${app.demo.receptionist.password}") String receptionistPassword,
            @Value("${app.demo.teacher.password}") String teacherPassword
    ) {
        this.authenticationManager = authenticationManager;
        this.staffRepository = staffRepository;
        this.adminPassword = adminPassword;
        this.receptionistPassword = receptionistPassword;
        this.teacherPassword = teacherPassword;
    }

    @GetMapping("/csrf")
    public CsrfToken csrfToken(@RequestAttribute("_csrf") CsrfToken csrfToken) {
        return csrfToken;
    }

    @GetMapping("/demo-accounts")
    public List<Map<String, String>> demoAccounts() {
        return List.of(
                Map.of("username", "admin", "password", adminPassword, "role", "ADMIN"),
                Map.of("username", "receptionist", "password", receptionistPassword, "role", "RECEPTIONIST"),
                Map.of("username", "teacher", "password", teacherPassword, "role", "TEACHER"));
    }

    @PostMapping("/login")
    public ResponseEntity<UserResponse> login(
            @Valid @RequestBody LoginRequest loginRequest,
            HttpServletRequest request
    ) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(
                            loginRequest.username(), loginRequest.password()));
        } catch (AuthenticationException exception) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return ResponseEntity.ok(toUserResponse(staffRepository.findByUsername(authentication.getName())
                .orElseThrow()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) {
        new SecurityContextLogoutHandler().logout(request, response, authentication);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public UserResponse currentUser(@AuthenticationPrincipal UserDetails userDetails) {
        return toUserResponse(staffRepository.findByUsername(userDetails.getUsername()).orElseThrow());
    }

    private UserResponse toUserResponse(Staff staff) {
        return new UserResponse(staff.id, staff.username, staff.fullName, staff.role.name());
    }
}
