package com.baiju13.attendx.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "teachers")
public class Teacher {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "employee_code", nullable = false, unique = true, length = 30)
    private String employeeCode;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Teacher() {
    }

    public Teacher(User user, String employeeCode, String fullName) {
        this.user = user;
        this.employeeCode = employeeCode;
        this.fullName = fullName;
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public String getEmployeeCode() { return employeeCode; }
    public String getFullName() { return fullName; }
    public Instant getCreatedAt() { return createdAt; }
}
