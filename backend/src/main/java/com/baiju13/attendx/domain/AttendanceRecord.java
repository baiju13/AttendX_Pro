package com.baiju13.attendx.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "attendance_records")
public class AttendanceRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private AttendanceStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AttendanceSource source;

    @CreationTimestamp
    @Column(name = "marked_at", nullable = false, updatable = false)
    private Instant markedAt;

    protected AttendanceRecord() {
    }

    public AttendanceRecord(AttendanceSession session, Student student,
                            AttendanceStatus status, AttendanceSource source) {
        this.session = session;
        this.student = student;
        this.status = status;
        this.source = source;
    }

    public void correctTo(AttendanceStatus status) {
        this.status = status;
        this.source = AttendanceSource.MANUAL;
    }

    public UUID getId() { return id; }
    public AttendanceSession getSession() { return session; }
    public Student getStudent() { return student; }
    public AttendanceStatus getStatus() { return status; }
    public AttendanceSource getSource() { return source; }
    public Instant getMarkedAt() { return markedAt; }
}

