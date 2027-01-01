package com.baiju13.attendx.repository;

import com.baiju13.attendx.domain.AttendanceSession;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceSessionRepository extends JpaRepository<AttendanceSession, UUID> {
    Page<AttendanceSession> findByAcademicClassIdOrderByStartedAtDesc(UUID classId, Pageable pageable);
    Optional<AttendanceSession> findFirstByAcademicClassIdAndEndedAtIsNullOrderByStartedAtDesc(UUID classId);
    long countByAcademicClassId(UUID classId);
}

