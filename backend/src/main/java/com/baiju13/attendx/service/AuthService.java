package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.Role;
import com.baiju13.attendx.domain.Student;
import com.baiju13.attendx.domain.User;
import com.baiju13.attendx.dto.AuthResponse;
import com.baiju13.attendx.dto.LoginRequest;
import com.baiju13.attendx.dto.RefreshRequest;
import com.baiju13.attendx.dto.RegisterRequest;
import com.baiju13.attendx.repository.StudentRepository;
import com.baiju13.attendx.repository.UserRepository;
import com.baiju13.attendx.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final StudentRepository studentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(UserRepository userRepository,
                       StudentRepository studentRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        if (studentRepository.findByRollNumber(request.rollNumber()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Roll number already registered");
        }
        User user = new User(email, passwordEncoder.encode(request.password()), Role.STUDENT);
        userRepository.save(user);
        Student student = new Student(user, request.rollNumber(), request.fullName());
        studentRepository.save(student);
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), jwtService.generateToken(user), refreshTokenService.issue(user));
    }

    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!user.isActive() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(), jwtService.generateToken(user), refreshTokenService.issue(user));
    }

    @Transactional
    public AuthResponse refresh(RefreshRequest request) {
        User user = refreshTokenService.rotate(request.refreshToken());
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Account is inactive");
        }
        return new AuthResponse(user.getId(), user.getEmail(), user.getRole(),
                jwtService.generateToken(user), refreshTokenService.issue(user));
    }

    public void logout(RefreshRequest request) {
        refreshTokenService.revoke(request.refreshToken());
    }
}

