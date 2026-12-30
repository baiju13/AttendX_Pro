package com.baiju13.attendx.repository;

import com.baiju13.attendx.domain.AttendanceSession;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, UUID> {
    List<AttendanceSession> findByAcademicClassIdOrderByStartedAtDesc(UUID classId);
    Optional<AttendanceSession> findFirstByAcademicClassIdAndEndedAtIsNullOrderByStartedAtDesc(UUID classId);
    long countByAcademicClassId(UUID classId);
}

