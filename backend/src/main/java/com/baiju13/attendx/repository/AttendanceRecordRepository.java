package com.baiju13.attendx.repository;

import com.baiju13.attendx.domain.AttendanceRecord;
import com.baiju13.attendx.domain.AttendanceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AttendanceRecordRepository extends JpaRepository<AttendanceRecord, UUID> {
    boolean existsBySessionIdAndStudentId(UUID sessionId, UUID studentId);
    Optional<AttendanceRecord> findBySessionIdAndStudentId(UUID sessionId, UUID studentId);
    List<AttendanceRecord> findBySessionId(UUID sessionId);
    Page<AttendanceRecord> findByStudentIdOrderByMarkedAtDesc(UUID studentId, Pageable pageable);
    long countByStudentIdAndStatus(UUID studentId, AttendanceStatus status);
    long countByStudentIdAndSessionAcademicClassIdAndStatus(UUID studentId, UUID classId, AttendanceStatus status);
}


