package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.AttendanceRecordResponse;
import com.baiju13.attendx.dto.AttendanceSummaryResponse;
import com.baiju13.attendx.dto.ClassResponse;
import com.baiju13.attendx.dto.DeviceResponse;
import com.baiju13.attendx.dto.RegisterDeviceRequest;
import com.baiju13.attendx.dto.MarkAttendanceRequest;
import com.baiju13.attendx.dto.PageResponse;
import org.springframework.data.domain.PageRequest;
import com.baiju13.attendx.service.AcademicService;
import com.baiju13.attendx.service.AttendanceService;
import com.baiju13.attendx.service.DeviceService;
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
    private final DeviceService deviceService;

    public StudentController(AcademicService academicService, AttendanceService attendanceService, DeviceService deviceService) {
        this.academicService = academicService;
        this.attendanceService = attendanceService;
        this.deviceService = deviceService;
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
    public PageResponse<AttendanceRecordResponse> history(Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return attendanceService.listMyRecords(userId(authentication),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)));
    }

    @GetMapping("/classes/{classId}/attendance-summary")
    public AttendanceSummaryResponse summary(Authentication authentication, @PathVariable UUID classId) {
        return attendanceService.getSummaryForClass(userId(authentication), classId);
    }

    @PostMapping("/devices")
    @ResponseStatus(HttpStatus.CREATED)
    public DeviceResponse registerDevice(Authentication authentication,
                                         @Valid @RequestBody RegisterDeviceRequest request) {
        return deviceService.register(userId(authentication), request);
    }

    @GetMapping("/devices/me")
    public DeviceResponse myDevice(Authentication authentication) {
        return deviceService.getMine(userId(authentication));
    }
    private UUID userId(Authentication authentication) {
        return (UUID) authentication.getPrincipal();
    }
}


