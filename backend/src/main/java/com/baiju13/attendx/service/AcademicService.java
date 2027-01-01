package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.AcademicClass;
import com.baiju13.attendx.domain.Enrollment;
import com.baiju13.attendx.domain.Subject;
import com.baiju13.attendx.dto.*;
import com.baiju13.attendx.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class AcademicService {

    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;
    private final StudentRepository studentRepository;
    private final AcademicClassRepository classRepository;
    private final EnrollmentRepository enrollmentRepository;

    public AcademicService(SubjectRepository subjectRepository,
                           TeacherRepository teacherRepository,
                           StudentRepository studentRepository,
                           AcademicClassRepository classRepository,
                           EnrollmentRepository enrollmentRepository) {
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
        this.studentRepository = studentRepository;
        this.classRepository = classRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional
    public SubjectResponse createSubject(CreateSubjectRequest request) {
        String code = request.code().trim().toUpperCase();
        if (subjectRepository.findByCode(code).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Subject code already exists");
        }
        Subject subject = subjectRepository.save(new Subject(code, request.name().trim()));
        return new SubjectResponse(subject.getId(), subject.getCode(), subject.getName());
    }

    @Transactional(readOnly = true)
    public List<SubjectResponse> listSubjects() {
        return subjectRepository.findAll().stream()
                .map(s -> new SubjectResponse(s.getId(), s.getCode(), s.getName()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TeacherResponse> listTeachers() {
        return teacherRepository.findAll().stream()
                .map(t -> new TeacherResponse(t.getId(), t.getUser().getId(),
                        t.getUser().getEmail(), t.getFullName(), t.getEmployeeCode(), t.getUser().isActive()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> listStudents() {
        return studentRepository.findAll().stream()
                .map(s -> new StudentResponse(s.getId(), s.getUser().getId(),
                        s.getUser().getEmail(), s.getFullName(), s.getRollNumber(), s.getUser().isActive()))
                .toList();
    }

    @Transactional
    public ClassResponse createClass(CreateClassRequest request) {
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Subject not found"));
        var teacher = teacherRepository.findById(request.teacherId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher not found"));
        String section = request.section().trim().toUpperCase();
        if (classRepository.existsBySubjectIdAndTeacherIdAndSectionAndSemester(
                subject.getId(), teacher.getId(), section, request.semester())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Class already exists");
        }
        AcademicClass academicClass = classRepository.save(
                new AcademicClass(subject, teacher, section, request.semester()));
        return toClassResponse(academicClass);
    }

    @Transactional(readOnly = true)
    public List<ClassResponse> listClasses() {
        return classRepository.findAll().stream()
                .map(this::toClassResponse)
                .toList();
    }

    @Transactional
    public EnrollmentResponse enrollStudent(EnrollStudentRequest request) {
        AcademicClass academicClass = classRepository.findById(request.classId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Class not found"));
        var student = studentRepository.findById(request.studentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student not found"));
        if (enrollmentRepository.existsByAcademicClassIdAndStudentId(academicClass.getId(), student.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Student already enrolled in this class");
        }
        Enrollment enrollment = enrollmentRepository.save(new Enrollment(academicClass, student));
        return toEnrollmentResponse(enrollment);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> listEnrollmentsForClass(UUID classId) {
        return enrollmentRepository.findByAcademicClassId(classId).stream()
                .map(this::toEnrollmentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClassResponse> listClassesForTeacher(UUID teacherUserId) {
        var teacher = teacherRepository.findByUserId(teacherUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Teacher profile not found"));
        return classRepository.findByTeacherId(teacher.getId()).stream()
                .map(this::toClassResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ClassResponse> listClassesForStudent(UUID studentUserId) {
        var student = studentRepository.findByUserId(studentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Student profile not found"));
        return enrollmentRepository.findByStudentId(student.getId()).stream()
                .map(e -> toClassResponse(e.getAcademicClass()))
                .toList();
    }

    private ClassResponse toClassResponse(AcademicClass c) {
        return new ClassResponse(c.getId(), c.getSubject().getCode(), c.getSubject().getName(),
                c.getTeacher().getFullName(), c.getSection(), c.getSemester());
    }

    private EnrollmentResponse toEnrollmentResponse(Enrollment e) {
        return new EnrollmentResponse(e.getId(), e.getAcademicClass().getId(),
                e.getAcademicClass().getSubject().getCode(), e.getAcademicClass().getSection(),
                e.getStudent().getFullName(), e.getStudent().getRollNumber());
    }
}

