package com.baiju13.attendx.controller;

import com.baiju13.attendx.dto.CreateTeacherRequest;
import com.baiju13.attendx.dto.UserResponse;
import com.baiju13.attendx.service.AdminService;
import com.baiju13.attendx.service.DeviceService;
import jakarta.validation.Valid;

import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final DeviceService deviceService;

    public AdminController(AdminService adminService, DeviceService deviceService) {
        this.adminService = adminService;
        this.deviceService = deviceService;
    }

    @PostMapping("/teachers")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createTeacher(@Valid @RequestBody CreateTeacherRequest request) {
        return adminService.createTeacher(request);
    }

    @DeleteMapping("/users/{userId}/devices")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetDevices(@PathVariable UUID userId) {
        deviceService.resetForUser(userId);
    }
}

