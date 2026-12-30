package com.baiju13.attendx.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "used_qr_nonces")
public class UsedQrNonce {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private AttendanceSession session;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(nullable = false, length = 100)
    private String nonce;

    @CreationTimestamp
    @Column(name = "used_at", nullable = false, updatable = false)
    private Instant usedAt;

    protected UsedQrNonce() {
    }

    public UsedQrNonce(AttendanceSession session, Student student, String nonce) {
        this.session = session;
        this.student = student;
        this.nonce = nonce;
    }

    public UUID getId() { return id; }
    public String getNonce() { return nonce; }
    public Instant getUsedAt() { return usedAt; }
}
