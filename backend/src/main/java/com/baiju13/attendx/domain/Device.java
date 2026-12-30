package com.baiju13.attendx.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "devices")
public class Device {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "device_id", nullable = false, length = 255)
    private String deviceId;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Device() {
    }

    public Device(User user, String deviceId) {
        this.user = user;
        this.deviceId = deviceId;
    }

    public void activate() { this.active = true; }
    public void deactivate() { this.active = false; }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public String getDeviceId() { return deviceId; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
