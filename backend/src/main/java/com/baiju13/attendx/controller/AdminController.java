package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.AuditLogResponse;
import com.baiju13.attendx.dto.CreateTeacherRequest;
import com.baiju13.attendx.dto.UserResponse;
import com.baiju13.attendx.service.AdminService;
import com.baiju13.attendx.service.AuditService;
import com.baiju13.attendx.service.DeviceService;
import jakarta.validation.Valid;

import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final DeviceService deviceService;
    private final AuditService auditService;

    public AdminController(AdminService adminService, DeviceService deviceService, AuditService auditService) {
        this.adminService = adminService;
        this.deviceService = deviceService;
        this.auditService = auditService;
    }

    @PostMapping("/teachers")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createTeacher(@Valid @RequestBody CreateTeacherRequest request) {
        return adminService.createTeacher(request);
    }

    @DeleteMapping("/users/{userId}/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetDevices(Authentication authentication, @PathVariable UUID userId) {
        deviceService.resetForUser((UUID) authentication.getPrincipal(), userId);
    }

    @GetMapping("/audit-logs")
    public List<AuditLogResponse> auditLogs() {
        return auditService.listRecent();
    }
}


