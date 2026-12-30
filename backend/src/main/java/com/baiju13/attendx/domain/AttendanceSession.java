package com.baiju13.attendx.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "attendance_sessions")
public class AttendanceSession {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_id", nullable = false)
    private AcademicClass academicClass;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "radius_m", nullable = false)
    private int radiusM;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AttendanceSession() {
    }

    public AttendanceSession(AcademicClass academicClass, double latitude, double longitude, int radiusM) {
        this.academicClass = academicClass;
        this.startedAt = Instant.now();
        this.latitude = latitude;
        this.longitude = longitude;
        this.radiusM = radiusM;
    }

    public void end() {
        this.endedAt = Instant.now();
    }

    public boolean isActive() {
        return endedAt == null;
    }

    public UUID getId() { return id; }
    public AcademicClass getAcademicClass() { return academicClass; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getEndedAt() { return endedAt; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public int getRadiusM() { return radiusM; }
    public Instant getCreatedAt() { return createdAt; }
}
