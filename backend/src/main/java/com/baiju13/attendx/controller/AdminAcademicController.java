package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.*;
import com.baiju13.attendx.service.AcademicService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin")
public class AdminAcademicController {

    private final AcademicService academicService;

    public AdminAcademicController(AcademicService academicService) {
        this.academicService = academicService;
    }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public SubjectResponse createSubject(@Valid @RequestBody CreateSubjectRequest request) {
        return academicService.createSubject(request);
    }

    @GetMapping("/subjects")
    public List<SubjectResponse> listSubjects() {
        return academicService.listSubjects();
    }

    @GetMapping("/teachers")
    public List<TeacherResponse> listTeachers() {
        return academicService.listTeachers();
    }

    @GetMapping("/students")
    public List<StudentResponse> listStudents() {
        return academicService.listStudents();
    }

    @PostMapping("/classes")
    @ResponseStatus(HttpStatus.CREATED)
    public ClassResponse createClass(@Valid @RequestBody CreateClassRequest request) {
        return academicService.createClass(request);
    }

    @GetMapping("/classes")
    public List<ClassResponse> listClasses() {
        return academicService.listClasses();
    }

    @PostMapping("/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentResponse enrollStudent(@Valid @RequestBody EnrollStudentRequest request) {
        return academicService.enrollStudent(request);
    }

    @GetMapping("/classes/{classId}/enrollments")
    public List<EnrollmentResponse> listEnrollments(@PathVariable UUID classId) {
        return academicService.listEnrollmentsForClass(classId);
    }
}
