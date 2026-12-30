package com.baiju13.attendx.repository;

import com.baiju13.attendx.domain.AcademicClass;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AcademicClassRepository extends JpaRepository<AcademicClass, UUID> {
    List<AcademicClass> findByTeacherId(UUID teacherId);
    boolean existsBySubjectIdAndTeacherIdAndSectionAndSemester(UUID subjectId, UUID teacherId, String section, int semester);
}

