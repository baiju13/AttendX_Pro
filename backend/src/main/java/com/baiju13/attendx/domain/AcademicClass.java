package com.baiju13.attendx.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "classes")
public class AcademicClass {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    private Teacher teacher;

    @Column(nullable = false, length = 10)
    private String section;

    @Column(nullable = false)
    private int semester;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AcademicClass() {
    }

    public AcademicClass(Subject subject, Teacher teacher, String section, int semester) {
        this.subject = subject;
        this.teacher = teacher;
        this.section = section;
        this.semester = semester;
    }

    public UUID getId() { return id; }
    public Subject getSubject() { return subject; }
    public Teacher getTeacher() { return teacher; }
    public String getSection() { return section; }
    public int getSemester() { return semester; }
    public Instant getCreatedAt() { return createdAt; }
}
