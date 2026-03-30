package com.scuoladimusica.service;

import com.scuoladimusica.exception.BusinessRuleException;
import com.scuoladimusica.exception.DuplicateResourceException;
import com.scuoladimusica.exception.ResourceNotFoundException;
import com.scuoladimusica.model.dto.response.EnrollmentResponse;
import com.scuoladimusica.model.entity.Enrollment;
import com.scuoladimusica.model.entity.Student;
import com.scuoladimusica.repository.CourseRepository;
import com.scuoladimusica.repository.EnrollmentRepository;
import com.scuoladimusica.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class EnrollmentService {

    @Autowired
    private EnrollmentRepository enrollmentRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private CourseRepository courseRepository;

    public EnrollmentResponse enrollStudent(String matricola, String codiceCorso, int annoIscrizione) {
        Student student = studentRepository.findByMatricola(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Studente non trovato"));
        var course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        if (enrollmentRepository.existsByStudentIdAndCourseId(student.getId(), course.getId())) {
            throw new DuplicateResourceException("Studente già iscritto al corso");
        }
        Enrollment enrollment = Enrollment.builder()
                .student(student)
                .course(course)
                .annoIscrizione(annoIscrizione)
                .build();
        Enrollment saved = enrollmentRepository.save(enrollment);
        return toResponse(saved);
    }

    public EnrollmentResponse registerVote(String matricola, String codiceCorso, int voto) {
        Enrollment enrollment = enrollmentRepository.findByStudentMatricolaAndCourseCodiceCorso(matricola, codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Iscrizione non trovata"));
        if (voto < 18 || voto > 30) {
            throw new BusinessRuleException("Il voto deve essere compreso tra 18 e 30");
        }
        enrollment.setVotoFinale(voto);
        Enrollment updated = enrollmentRepository.save(enrollment);
        return toResponse(updated);
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getEnrollmentsByStudent(String matricola) {
        Student student = studentRepository.findByMatricola(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Studente non trovato"));
        return enrollmentRepository.findByStudentId(student.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EnrollmentResponse> getEnrollmentsByCourse(String codiceCorso) {
        var course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        return enrollmentRepository.findByCourseId(course.getId()).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    private EnrollmentResponse toResponse(Enrollment e) {
        return new EnrollmentResponse(
                e.getId(),
                e.getStudent().getMatricola(),
                e.getStudent().getNomeCompleto(),
                e.getCourse().getCodiceCorso(),
                e.getCourse().getNome(),
                e.getAnnoIscrizione(),
                e.getVotoFinale()
        );
    }
}
