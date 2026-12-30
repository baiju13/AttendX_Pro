package com.baiju13.attendx.repository;

import com.baiju13.attendx.domain.Device;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DeviceRepository extends JpaRepository<Device, UUID> {
    Optional<Device> findByUserIdAndActiveTrue(UUID userId);
    Optional<Device> findByUserIdAndDeviceId(UUID userId, String deviceId);
    List<Device> findByUserId(UUID userId);
}
