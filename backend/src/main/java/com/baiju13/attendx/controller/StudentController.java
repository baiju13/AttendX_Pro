package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.AttendanceRecordResponse;
import com.baiju13.attendx.dto.AttendanceSummaryResponse;
import com.baiju13.attendx.dto.ClassResponse;
import com.baiju13.attendx.dto.MarkAttendanceRequest;
import com.baiju13.attendx.service.AcademicService;
import com.baiju13.attendx.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/student")
public class StudentController {

    private final AcademicService academicService;
    private final AttendanceService attendanceService;

    public StudentController(AcademicService academicService, AttendanceService attendanceService) {
        this.academicService = academicService;
        this.attendanceService = attendanceService;
    }

    @GetMapping("/classes")
    public List<ClassResponse> myClasses(Authentication authentication) {
        return academicService.listClassesForStudent(userId(authentication));
    }

    @PostMapping("/attendance/mark")
    @ResponseStatus(HttpStatus.CREATED)
    public AttendanceRecordResponse markAttendance(Authentication authentication,
                                                   @Valid @RequestBody MarkAttendanceRequest request) {
        return attendanceService.markAttendance(userId(authentication), request);
    }

    @GetMapping("/attendance/history")
    public List<AttendanceRecordResponse> history(Authentication authentication) {
        return attendanceService.listMyRecords(userId(authentication));
    }

    @GetMapping("/classes/{classId}/attendance-summary")
    public AttendanceSummaryResponse summary(Authentication authentication, @PathVariable UUID classId) {
        return attendanceService.getSummaryForClass(userId(authentication), classId);
    }

    private UUID userId(Authentication authentication) {
        return (UUID) authentication.getPrincipal();
    }
}

