package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.ClassResponse;
import com.baiju13.attendx.service.AcademicService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/teacher")
public class TeacherController {

    private final AcademicService academicService;

    public TeacherController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @GetMapping("/classes")
    public List<ClassResponse> myClasses(Authentication authentication) {
        UUID userId = (UUID) authentication.getPrincipal();
        return academicService.listClassesForTeacher(userId);
    }
}
