package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.Role;
import com.baiju13.attendx.domain.Teacher;
import com.baiju13.attendx.domain.User;
import com.baiju13.attendx.dto.CreateTeacherRequest;
import com.baiju13.attendx.dto.ResetPasswordRequest;
import com.baiju13.attendx.dto.SetActiveRequest;
import com.baiju13.attendx.dto.UserResponse;
import com.baiju13.attendx.repository.RefreshTokenRepository;
import com.baiju13.attendx.repository.TeacherRepository;
import com.baiju13.attendx.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final TeacherRepository teacherRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public AdminService(UserRepository userRepository,
                        TeacherRepository teacherRepository,
                        RefreshTokenRepository refreshTokenRepository,
                        PasswordEncoder passwordEncoder,
                        AuditService auditService) {
        this.userRepository = userRepository;
        this.teacherRepository = teacherRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    @Transactional
    public UserResponse createTeacher(CreateTeacherRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        if (teacherRepository.findByEmployeeCode(request.employeeCode()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Employee code already registered");
        }
        User user = new User(email, passwordEncoder.encode(request.password()), Role.TEACHER);
        userRepository.save(user);
        Teacher teacher = new Teacher(user, request.employeeCode(), request.fullName());
        teacherRepository.save(teacher);
        return new UserResponse(user.getId(), user.getEmail(), user.getRole().name(), teacher.getFullName());
    }

    @Transactional
    public void resetPassword(UUID actorId, UUID userId, ResetPasswordRequest request) {
        User user = findManageableUser(userId);
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.deleteByUser_Id(userId);
        auditService.log(actorId, "PASSWORD_RESET", "USER", userId, user.getEmail());
    }

    @Transactional
    public void setActive(UUID actorId, UUID userId, SetActiveRequest request) {
        User user = findManageableUser(userId);
        user.setActive(request.active());
        userRepository.save(user);
        if (!request.active()) {
            refreshTokenRepository.deleteByUser_Id(userId);
        }
        auditService.log(actorId, request.active() ? "ACCOUNT_ACTIVATED" : "ACCOUNT_DEACTIVATED",
                "USER", userId, user.getEmail());
    }

    private User findManageableUser(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getRole() == Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Admin accounts cannot be modified here");
        }
        return user;
    }
}
