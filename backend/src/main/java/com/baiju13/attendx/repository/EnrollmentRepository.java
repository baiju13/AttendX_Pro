package com.baiju13.attendx.repository;

import com.baiju13.attendx.domain.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface EnrollmentRepository extends JpaRepository<Enrollment, UUID> {
    List<Enrollment> findByAcademicClassId(UUID classId);
    List<Enrollment> findByStudentId(UUID studentId);
    boolean existsByAcademicClassIdAndStudentId(UUID classId, UUID studentId);
}
