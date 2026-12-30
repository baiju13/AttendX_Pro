package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.UserResponse;
import com.baiju13.attendx.repository.StudentRepository;
import com.baiju13.attendx.repository.TeacherRepository;
import com.baiju13.attendx.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class MeController {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final TeacherRepository teacherRepository;

    public MeController(UserRepository userRepository,
                        StudentRepository studentRepository,
                        TeacherRepository teacherRepository) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.teacherRepository = teacherRepository;
    }

    @GetMapping("/me")
    public UserResponse me(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        var user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));
        String fullName = switch (user.getRole()) {
            case STUDENT -> studentRepository.findByUserId(userId).map(s -> s.getFullName()).orElse(null);
            case TEACHER -> teacherRepository.findByUserId(userId).map(t -> t.getFullName()).orElse(null);
            case ADMIN -> "Administrator";
        };
        return new UserResponse(user.getId(), user.getEmail(), user.getRole().name(), fullName);
    }
}
