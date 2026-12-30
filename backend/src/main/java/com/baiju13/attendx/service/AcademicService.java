package com.baiju13.attendx.service;

import com.baiju13.attendx.domain.AcademicClass;
import com.baiju13.attendx.domain.Subject;
import com.baiju13.attendx.dto.*;
import com.baiju13.attendx.repository.AcademicClassRepository;
import com.baiju13.attendx.repository.SubjectRepository;
import com.baiju13.attendx.repository.TeacherRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class AcademicService {

    private final SubjectRepository subjectRepository;
    private final TeacherRepository teacherRepository;
    private final AcademicClassRepository classRepository;

    public AcademicService(SubjectRepository subjectRepository,
                           TeacherRepository teacherRepository,
                           AcademicClassRepository classRepository) {
        this.subjectRepository = subjectRepository;
        this.teacherRepository = teacherRepository;
        this.classRepository = classRepository;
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
                        t.getUser().getEmail(), t.getFullName(), t.getEmployeeCode()))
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

    private ClassResponse toClassResponse(AcademicClass c) {
        return new ClassResponse(c.getId(), c.getSubject().getCode(), c.getSubject().getName(),
                c.getTeacher().getFullName(), c.getSection(), c.getSemester());
    }
}
