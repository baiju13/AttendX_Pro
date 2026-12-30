package com.baiju13.attendx.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "students")
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "roll_number", nullable = false, unique = true, length = 30)
    private String rollNumber;

    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Student() {
    }

    public Student(User user, String rollNumber, String fullName) {
        this.user = user;
        this.rollNumber = rollNumber;
        this.fullName = fullName;
    }

    public UUID getId() { return id; }
    public User getUser() { return user; }
    public String getRollNumber() { return rollNumber; }
    public String getFullName() { return fullName; }
    public Instant getCreatedAt() { return createdAt; }
}
