package com.orgflow.orgflow.service;

import com.orgflow.orgflow.entity.Staff;
import com.orgflow.orgflow.repository.StaffRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final StaffRepository staffRepository;

    public DatabaseUserDetailsService(StaffRepository staffRepository) {
        this.staffRepository = staffRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) {
        Staff staff = staffRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid username or password."));
        return User.withUsername(staff.username)
                .password(staff.passwordHash)
                .roles(staff.role.name())
                .disabled(!staff.active)
                .build();
    }
}
