package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.*;
import com.baiju13.attendx.dto.*;
import com.baiju13.attendx.repository.*;
import com.baiju13.attendx.security.QrTokenService;
import io.jsonwebtoken.Claims;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AttendanceService {

    private static final long LATE_AFTER_MINUTES = 10;

    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final AcademicClassRepository classRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceSessionRepository sessionRepository;
    private final AttendanceRecordRepository recordRepository;
    private final UsedQrNonceRepository nonceRepository;
    private final QrTokenService qrTokenService;
    private final DeviceRepository deviceRepository;
    private final AuditService auditService;
    private final SessionEventService sessionEventService;

    public AttendanceService(TeacherRepository teacherRepository,
                             StudentRepository studentRepository,
                             AcademicClassRepository classRepository,
                             EnrollmentRepository enrollmentRepository,
                             AttendanceSessionRepository sessionRepository,
                             AttendanceRecordRepository recordRepository,
                             UsedQrNonceRepository nonceRepository,
                             QrTokenService qrTokenService,
                             DeviceRepository deviceRepository,
                             AuditService auditService,
                             SessionEventService sessionEventService) {
        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.sessionRepository = sessionRepository;
        this.recordRepository = recordRepository;
        this.nonceRepository = nonceRepository;
        this.qrTokenService = qrTokenService;
        this.deviceRepository = deviceRepository;
        this.auditService = auditService;
        this.sessionEventService = sessionEventService;
    }

    @Transactional
    public SessionResponse startSession(UUID teacherUserId, UUID classId, StartSessionRequest request) {
        Teacher teacher = getTeacher(teacherUserId);
        AcademicClass academicClass = getOwnedClass(teacher, classId);
        sessionRepository.findFirstByAcademicClassIdAndEndedAtIsNullOrderByStartedAtDesc(classId)
                .ifPresent(s -> {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "An active session already exists for this class");
                });
        AttendanceSession session = sessionRepository.save(new AttendanceSession(
                academicClass, request.latitude(), request.longitude(), request.radiusM()));
        auditService.log(teacherUserId, "SESSION_STARTED", "SESSION", session.getId(), "classId=" + classId);
        return toSessionResponse(session);
    }

    @Transactional
    public SessionResponse endSession(UUID teacherUserId, UUID sessionId) {
        Teacher teacher = getTeacher(teacherUserId);
        AttendanceSession session = getOwnedSession(teacher, sessionId);
        if (!session.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session already ended");
        }
        session.end();
        auditService.log(teacherUserId, "SESSION_ENDED", "SESSION", session.getId(), null);
        sessionEventService.publishEnded(sessionId);
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public PageResponse<SessionResponse> listSessionsForClass(UUID teacherUserId, UUID classId, Pageable pageable) {
        Teacher teacher = getTeacher(teacherUserId);
        getOwnedClass(teacher, classId);
        return PageResponse.from(sessionRepository.findByAcademicClassIdOrderByStartedAtDesc(classId, pageable)
                .map(this::toSessionResponse));
    }

    @Transactional(readOnly = true)
    public QrTokenResponse generateQrToken(UUID teacherUserId, UUID sessionId) {
        Teacher teacher = getTeacher(teacherUserId);
        AttendanceSession session = getOwnedSession(teacher, sessionId);
        if (!session.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session has ended");
        }
        QrTokenService.QrToken qr = qrTokenService.generate(session.getId());
        return new QrTokenResponse(session.getId(), qr.token(), qr.expiresAt());
    }

    @Transactional
    public AttendanceRecordResponse markAttendance(UUID studentUserId, MarkAttendanceRequest request) {
        Student student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));

        var boundDevice = deviceRepository.findByUserIdAndActiveTrue(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "No device bound to this account. Register your device first."));
        if (!boundDevice.getDeviceId().equals(request.deviceId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "This device is not bound to your account");
        }

        Claims claims;
        try {
            claims = qrTokenService.parse(request.qrToken());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired QR code");
        }
        UUID sessionId = UUID.fromString(claims.getSubject());
        String nonce = claims.get("nonce", String.class);

        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
        if (!session.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session has ended");
        }
        UUID classId = session.getAcademicClass().getId();
        if (!enrollmentRepository.existsByAcademicClassIdAndStudentId(classId, student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not enrolled in this class");
        }
        double distance = haversineMeters(session.getLatitude(), session.getLongitude(),
                request.latitude(), request.longitude());
        if (distance > session.getRadiusM()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "You are outside the allowed radius (" + Math.round(distance) + "m away)");
        }
        if (recordRepository.existsBySessionIdAndStudentId(sessionId, student.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Attendance already marked");
        }
        if (nonceRepository.existsBySessionIdAndStudentIdAndNonce(sessionId, student.getId(), nonce)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "QR code already used");
        }

        AttendanceStatus status = Duration.between(session.getStartedAt(), Instant.now()).toMinutes() > LATE_AFTER_MINUTES
                ? AttendanceStatus.LATE
                : AttendanceStatus.PRESENT;
        AttendanceRecord record = recordRepository.saveAndFlush(
                new AttendanceRecord(session, student, status, AttendanceSource.QR));
        nonceRepository.save(new UsedQrNonce(session, student, nonce));
        AttendanceRecordResponse response = toRecordResponse(record);
        sessionEventService.publishRecord(sessionId, response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<AttendanceRecordResponse> listRecordsForSession(UUID teacherUserId, UUID sessionId) {
        Teacher teacher = getTeacher(teacherUserId);
        getOwnedSession(teacher, sessionId);
        return recordRepository.findBySessionId(sessionId).stream()
                .map(this::toRecordResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PageResponse<AttendanceRecordResponse> listMyRecords(UUID studentUserId, Pageable pageable) {
        Student student = getStudent(studentUserId);
        return PageResponse.from(recordRepository.findByStudentIdOrderByMarkedAtDesc(student.getId(), pageable)
                .map(this::toRecordResponse));
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getSummaryForClass(UUID studentUserId, UUID classId) {
        Student student = getStudent(studentUserId);
        AcademicClass academicClass = classRepository.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class not found"));
        if (!enrollmentRepository.existsByAcademicClassIdAndStudentId(classId, student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not enrolled in this class");
        }
        long total = sessionRepository.countByAcademicClassId(classId);
        long present = recordRepository.countByStudentIdAndSessionAcademicClassIdAndStatus(
                student.getId(), classId, AttendanceStatus.PRESENT);
        long late = recordRepository.countByStudentIdAndSessionAcademicClassIdAndStatus(
                student.getId(), classId, AttendanceStatus.LATE);
        long absent = Math.max(0, total - present - late);
        double percentage = total == 0 ? 0.0 : Math.round((present + late) * 10000.0 / total) / 100.0;
        return new AttendanceSummaryResponse(classId, academicClass.getSubject().getCode(),
                academicClass.getSection(), total, present, late, absent, percentage);
    }

    @Transactional(readOnly = true)
    public void verifySessionOwnership(UUID teacherUserId, UUID sessionId) {
        Teacher teacher = getTeacher(teacherUserId);
        getOwnedSession(teacher, sessionId);
    }

    private Student getStudent(UUID studentUserId) {
        return studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));
    }
    @Transactional
    public AttendanceRecordResponse manualMark(UUID teacherUserId, UUID sessionId, ManualMarkRequest request) {
        Teacher teacher = getTeacher(teacherUserId);
        AttendanceSession session = getOwnedSession(teacher, sessionId);
        Student student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        if (!enrollmentRepository.existsByAcademicClassIdAndStudentId(
                session.getAcademicClass().getId(), student.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Student is not enrolled in this class");
        }
        AttendanceRecord record = recordRepository.findBySessionIdAndStudentId(sessionId, student.getId())
                .map(existing -> {
                    existing.correctTo(request.status());
                    return existing;
                })
                .orElseGet(() -> recordRepository.saveAndFlush(
                        new AttendanceRecord(session, student, request.status(), AttendanceSource.MANUAL)));
        auditService.log(teacherUserId, "MANUAL_MARK", "ATTENDANCE_RECORD", record.getId(), "studentId=" + student.getId() + " status=" + request.status());
        AttendanceRecordResponse response = toRecordResponse(record);
        sessionEventService.publishRecord(sessionId, response);
        return response;
    }
    @Transactional(readOnly = true)
    public List<RosterEntryResponse> getRoster(UUID teacherUserId, UUID classId) {
        Teacher teacher = getTeacher(teacherUserId);
        getOwnedClass(teacher, classId);
        long total = sessionRepository.countByAcademicClassId(classId);
        return enrollmentRepository.findByAcademicClassId(classId).stream()
                .map(enrollment -> {
                    Student student = enrollment.getStudent();
                    long present = recordRepository.countByStudentIdAndSessionAcademicClassIdAndStatus(
                            student.getId(), classId, AttendanceStatus.PRESENT);
                    long late = recordRepository.countByStudentIdAndSessionAcademicClassIdAndStatus(
                            student.getId(), classId, AttendanceStatus.LATE);
                    long absent = Math.max(0, total - present - late);
                    double percentage = total == 0 ? 0.0
                            : Math.round((present + late) * 10000.0 / total) / 100.0;
                    return new RosterEntryResponse(student.getId(), student.getFullName(),
                            student.getRollNumber(), present, late, absent, percentage);
                })
                .sorted(java.util.Comparator.comparingDouble(RosterEntryResponse::percentage))
                .toList();
    }
    private double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        double earthRadius = 6371000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return earthRadius * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    private Teacher getTeacher(UUID teacherUserId) {
        return teacherRepository.findByUserId(teacherUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher profile not found"));
    }

    private AcademicClass getOwnedClass(Teacher teacher, UUID classId) {
        AcademicClass academicClass = classRepository.findById(classId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class not found"));
        if (!academicClass.getTeacher().getId().equals(teacher.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this class");
        }
        return academicClass;
    }

    private AttendanceSession getOwnedSession(Teacher teacher, UUID sessionId) {
        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
        if (!session.getAcademicClass().getTeacher().getId().equals(teacher.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this session");
        }
        return session;
    }

    private SessionResponse toSessionResponse(AttendanceSession s) {
        return new SessionResponse(s.getId(), s.getAcademicClass().getId(),
                s.getAcademicClass().getSubject().getCode(), s.getAcademicClass().getSection(),
                s.getStartedAt(), s.getEndedAt(), s.isActive(),
                s.getLatitude(), s.getLongitude(), s.getRadiusM());
    }

    private AttendanceRecordResponse toRecordResponse(AttendanceRecord r) {
        return new AttendanceRecordResponse(r.getId(), r.getSession().getId(), r.getStudent().getId(),
                r.getSession().getAcademicClass().getSubject().getCode(),
                r.getStudent().getFullName(), r.getStudent().getRollNumber(),
                r.getStatus().name(), r.getSource().name(), r.getMarkedAt());
    }
}








