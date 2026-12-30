package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.Role;
import com.baiju13.attendx.domain.Teacher;
import com.baiju13.attendx.domain.User;
import com.baiju13.attendx.dto.CreateTeacherRequest;
import com.baiju13.attendx.dto.UserResponse;
import com.baiju13.attendx.repository.TeacherRepository;
import com.baiju13.attendx.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final TeacherRepository teacherRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository,
                        TeacherRepository teacherRepository,
                        PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.teacherRepository = teacherRepository;
        this.passwordEncoder = passwordEncoder;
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
}
