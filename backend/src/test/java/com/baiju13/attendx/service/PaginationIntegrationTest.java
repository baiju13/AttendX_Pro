package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.*;
import com.baiju13.attendx.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class PaginationIntegrationTest {

    @Autowired private AttendanceService attendanceService;
    @Autowired private UserRepository userRepository;
    @Autowired private TeacherRepository teacherRepository;
    @Autowired private StudentRepository studentRepository;
    @Autowired private SubjectRepository subjectRepository;
    @Autowired private AcademicClassRepository classRepository;
    @Autowired private AttendanceSessionRepository sessionRepository;
    @Autowired private AttendanceRecordRepository recordRepository;

    @Test
    void historyAndSessionsArePaginated() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User teacherUser = userRepository.save(new User("t-" + suffix + "@attendx.local", "hash", Role.TEACHER));
        Teacher teacher = teacherRepository.save(new Teacher(teacherUser, "E" + suffix, "Teacher"));
        User studentUser = userRepository.save(new User("s-" + suffix + "@attendx.local", "hash", Role.STUDENT));
        Student student = studentRepository.save(new Student(studentUser, "R" + suffix, "Student"));
        Subject subject = subjectRepository.save(new Subject("CS" + suffix, "Subject"));
        AcademicClass cls = classRepository.save(new AcademicClass(subject, teacher, "A", 5));

        for (int i = 0; i < 25; i++) {
            AttendanceSession session = sessionRepository.save(new AttendanceSession(cls, 23.3, 85.3, 100));
            recordRepository.save(new AttendanceRecord(session, student, AttendanceStatus.PRESENT, AttendanceSource.QR));
        }

        var historyPage0 = attendanceService.listMyRecords(studentUser.getId(), PageRequest.of(0, 20));
        assertEquals(20, historyPage0.content().size());
        assertEquals(25, historyPage0.totalElements());
        assertEquals(2, historyPage0.totalPages());

        var historyPage1 = attendanceService.listMyRecords(studentUser.getId(), PageRequest.of(1, 20));
        assertEquals(5, historyPage1.content().size());
        assertEquals(1, historyPage1.page());

        var sessionsPage1 = attendanceService.listSessionsForClass(teacherUser.getId(), cls.getId(), PageRequest.of(1, 20));
        assertEquals(5, sessionsPage1.content().size());
        assertEquals(25, sessionsPage1.totalElements());
    }
}
