package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.Device;
import com.baiju13.attendx.domain.User;
import com.baiju13.attendx.dto.DeviceResponse;
import com.baiju13.attendx.dto.RegisterDeviceRequest;
import com.baiju13.attendx.repository.DeviceRepository;
import com.baiju13.attendx.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class DeviceService {

    private final DeviceRepository deviceRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    public DeviceService(DeviceRepository deviceRepository, UserRepository userRepository, AuditService auditService) {
        this.deviceRepository = deviceRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
    }

    @Transactional
    public DeviceResponse register(UUID userId, RegisterDeviceRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getEmail().startsWith("demo.")) {
            deviceRepository.findByUserId(userId).forEach(Device::deactivate);
        }
        var active = deviceRepository.findByUserIdAndActiveTrue(userId);
        if (active.isPresent()) {
            if (active.get().getDeviceId().equals(request.deviceId())) {
                return toResponse(active.get());
            }
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Another device is already bound to this account. Contact admin to reset.");
        }
        Device device = deviceRepository.findByUserIdAndDeviceId(userId, request.deviceId())
                .map(existing -> {
                    existing.activate();
                    return existing;
                })
                .orElseGet(() -> deviceRepository.saveAndFlush(new Device(user, request.deviceId())));
        auditService.log(userId, "DEVICE_BOUND", "DEVICE", device.getId(), "deviceId=" + request.deviceId());
        return toResponse(device);
    }

    @Transactional(readOnly = true)
    public DeviceResponse getMine(UUID userId) {
        return deviceRepository.findByUserIdAndActiveTrue(userId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No device bound"));
    }

    @Transactional
    public void resetForUser(UUID adminId, UUID userId) {
        deviceRepository.findByUserId(userId).forEach(Device::deactivate);
        auditService.log(adminId, "DEVICE_RESET", "USER", userId, null);
    }

    private DeviceResponse toResponse(Device device) {
        return new DeviceResponse(device.getId(), device.getDeviceId(), device.isActive(), device.getCreatedAt());
    }
}


