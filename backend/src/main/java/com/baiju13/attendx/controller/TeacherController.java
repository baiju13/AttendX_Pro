package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.AttendanceRecordResponse;
import com.baiju13.attendx.dto.ClassResponse;
import com.baiju13.attendx.dto.ManualMarkRequest;
import com.baiju13.attendx.dto.RosterEntryResponse;
import com.baiju13.attendx.dto.QrTokenResponse;
import com.baiju13.attendx.dto.SessionResponse;
import com.baiju13.attendx.dto.StartSessionRequest;
import com.baiju13.attendx.service.AcademicService;
import com.baiju13.attendx.service.AttendanceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/teacher")
public class TeacherController {

    private final AcademicService academicService;
    private final AttendanceService attendanceService;

    public TeacherController(AcademicService academicService, AttendanceService attendanceService) {
        this.academicService = academicService;
        this.attendanceService = attendanceService;
    }

    @GetMapping("/classes")
    public List<ClassResponse> myClasses(Authentication authentication) {
        return academicService.listClassesForTeacher(userId(authentication));
    }

    @PostMapping("/classes/{classId}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    public SessionResponse startSession(Authentication authentication,
                                        @PathVariable UUID classId,
                                        @Valid @RequestBody StartSessionRequest request) {
        return attendanceService.startSession(userId(authentication), classId, request);
    }

    @PostMapping("/sessions/{sessionId}/end")
    public SessionResponse endSession(Authentication authentication, @PathVariable UUID sessionId) {
        return attendanceService.endSession(userId(authentication), sessionId);
    }

    @GetMapping("/classes/{classId}/sessions")
    public List<SessionResponse> listSessions(Authentication authentication, @PathVariable UUID classId) {
        return attendanceService.listSessionsForClass(userId(authentication), classId);
    }

    @GetMapping("/sessions/{sessionId}/qr-token")
    public QrTokenResponse qrToken(Authentication authentication, @PathVariable UUID sessionId) {
        return attendanceService.generateQrToken(userId(authentication), sessionId);
    }

    @GetMapping("/sessions/{sessionId}/records")
    public List<AttendanceRecordResponse> sessionRecords(Authentication authentication, @PathVariable UUID sessionId) {
        return attendanceService.listRecordsForSession(userId(authentication), sessionId);
    }

    @PostMapping("/sessions/{sessionId}/manual-mark")
    public AttendanceRecordResponse manualMark(Authentication authentication, @PathVariable UUID sessionId,
                                               @Valid @RequestBody ManualMarkRequest request) {
        return attendanceService.manualMark(userId(authentication), sessionId, request);
    }

    @GetMapping("/classes/{classId}/roster")
    public List<RosterEntryResponse> roster(Authentication authentication, @PathVariable UUID classId) {
        return attendanceService.getRoster(userId(authentication), classId);
    }

    private UUID userId(Authentication authentication) {
        return (UUID) authentication.getPrincipal();
    }
}




