package com.scuoladimusica.service;

import com.scuoladimusica.exception.BusinessRuleException;
import com.scuoladimusica.exception.DuplicateResourceException;
import com.scuoladimusica.exception.ResourceNotFoundException;
import com.scuoladimusica.model.dto.request.TeacherRequest;
import com.scuoladimusica.model.dto.response.TeacherResponse;
import com.scuoladimusica.model.entity.Teacher;
import com.scuoladimusica.repository.CourseRepository;
import com.scuoladimusica.repository.TeacherRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class TeacherService {

    @Autowired
    private TeacherRepository teacherRepository;

    @Autowired
    private CourseRepository courseRepository;

    /**
     * TODO: Creare un nuovo insegnante.
     *
     * Requisiti: - Verificare unicità matricola insegnante
     * (DuplicateResourceException) - Verificare unicità CF
     * (DuplicateResourceException) - Validare che lo stipendio sia > 0
     * (BusinessRuleException) - Salvare e restituire la response
     *
     * Eccezioni da usare: DuplicateResourceException, BusinessRuleException
     */
    public TeacherResponse createTeacher(TeacherRequest request) {
        if (teacherRepository.existsByMatricolaInsegnante(request.matricolaInsegnante())) {
            throw new DuplicateResourceException("Matricola insegnante già esistente");
        }
        if (teacherRepository.existsByCf(request.cf())) {
            throw new DuplicateResourceException("Codice fiscale già esistente");
        }
        if (request.stipendio() == null || request.stipendio() <= 0) {
            throw new BusinessRuleException("Lo stipendio deve essere maggiore di 0");
        }
        Teacher teacher = Teacher.builder()
                .matricolaInsegnante(request.matricolaInsegnante())
                .cf(request.cf())
                .nome(request.nome())
                .cognome(request.cognome())
                .dataNascita(request.dataNascita())
                .telefono(request.telefono())
                .stipendio(request.stipendio())
                .specializzazione(request.specializzazione())
                .anniEsperienza(request.anniEsperienza())
                .build();
        Teacher saved = teacherRepository.save(teacher);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public TeacherResponse getTeacherByMatricola(String matricola) {
        Teacher teacher = teacherRepository.findByMatricolaInsegnante(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Insegnante non trovato"));
        return toResponse(teacher);
    }

    @Transactional(readOnly = true)
    public List<TeacherResponse> getAllTeachers() {
        return teacherRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public TeacherResponse updateTeacher(String matricola, TeacherRequest request) {
        Teacher teacher = teacherRepository.findByMatricolaInsegnante(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Insegnante non trovato"));
        teacher.setNome(request.nome());
        teacher.setCognome(request.cognome());
        teacher.setTelefono(request.telefono());
        teacher.setStipendio(request.stipendio());
        teacher.setSpecializzazione(request.specializzazione());
        teacher.setAnniEsperienza(request.anniEsperienza());
        Teacher updated = teacherRepository.save(teacher);
        return toResponse(updated);
    }

    public void deleteTeacher(String matricola) {
        Teacher teacher = teacherRepository.findByMatricolaInsegnante(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Insegnante non trovato"));
        teacherRepository.delete(teacher);
    }

    public void assignCourse(String matricolaInsegnante, String codiceCorso) {
        Teacher teacher = teacherRepository.findByMatricolaInsegnante(matricolaInsegnante)
                .orElseThrow(() -> new ResourceNotFoundException("Insegnante non trovato"));
        var course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        if (course.getTeacher() != null) {
            throw new BusinessRuleException("Corso già assegnato a un insegnante");
        }
        course.setTeacher(teacher);
        courseRepository.save(course);
    }

    private TeacherResponse toResponse(Teacher t) {
        return new TeacherResponse(
                t.getId(),
                t.getMatricolaInsegnante(),
                t.getCf(),
                t.getNome(),
                t.getCognome(),
                t.getNomeCompleto(),
                t.getDataNascita(),
                t.getTelefono(),
                t.getStipendio(),
                t.getSpecializzazione(),
                t.getAnniEsperienza(),
                t.getCourses() == null ? 0 : t.getCourses().size()
        );
    }
}
