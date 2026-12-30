package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.AcademicClass;
import com.baiju13.attendx.domain.AttendanceSession;
import com.baiju13.attendx.domain.Teacher;
import com.baiju13.attendx.dto.SessionResponse;
import com.baiju13.attendx.dto.StartSessionRequest;
import com.baiju13.attendx.repository.AcademicClassRepository;
import com.baiju13.attendx.repository.AttendanceSessionRepository;
import com.baiju13.attendx.repository.TeacherRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AttendanceService {

    private final TeacherRepository teacherRepository;
    private final AcademicClassRepository classRepository;
    private final AttendanceSessionRepository sessionRepository;

    public AttendanceService(TeacherRepository teacherRepository,
                             AcademicClassRepository classRepository,
                             AttendanceSessionRepository sessionRepository) {
        this.teacherRepository = teacherRepository;
        this.classRepository = classRepository;
        this.sessionRepository = sessionRepository;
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
        return toSessionResponse(session);
    }

    @Transactional
    public SessionResponse endSession(UUID teacherUserId, UUID sessionId) {
        Teacher teacher = getTeacher(teacherUserId);
        AttendanceSession session = sessionRepository.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found"));
        if (!session.getAcademicClass().getTeacher().getId().equals(teacher.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You do not own this session");
        }
        if (!session.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Session already ended");
        }
        session.end();
        return toSessionResponse(session);
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> listSessionsForClass(UUID teacherUserId, UUID classId) {
        Teacher teacher = getTeacher(teacherUserId);
        getOwnedClass(teacher, classId);
        return sessionRepository.findByAcademicClassIdOrderByStartedAtDesc(classId).stream()
                .map(this::toSessionResponse)
                .toList();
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

    private SessionResponse toSessionResponse(AttendanceSession s) {
        return new SessionResponse(s.getId(), s.getAcademicClass().getId(),
                s.getAcademicClass().getSubject().getCode(), s.getAcademicClass().getSection(),
                s.getStartedAt(), s.getEndedAt(), s.isActive(),
                s.getLatitude(), s.getLongitude(), s.getRadiusM());
    }
}
