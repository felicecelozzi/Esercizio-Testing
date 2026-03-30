package com.scuoladimusica.service;

import com.scuoladimusica.exception.BusinessRuleException;
import com.scuoladimusica.exception.DuplicateResourceException;
import com.scuoladimusica.exception.ResourceNotFoundException;
import com.scuoladimusica.model.dto.request.CourseRequest;
import com.scuoladimusica.model.dto.request.LessonRequest;
import com.scuoladimusica.model.dto.response.CourseResponse;
import com.scuoladimusica.model.dto.response.LessonResponse;
import com.scuoladimusica.model.entity.Course;
import com.scuoladimusica.model.entity.Lesson;
import com.scuoladimusica.repository.CourseRepository;
import com.scuoladimusica.repository.InstrumentRepository;
import com.scuoladimusica.repository.LessonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class CourseService {

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private LessonRepository lessonRepository;

    @Autowired
    private InstrumentRepository instrumentRepository;

    public CourseResponse createCourse(CourseRequest request) {
        if (courseRepository.existsByCodiceCorso(request.codiceCorso())) {
            throw new DuplicateResourceException("Codice corso già esistente");
        }
        if (!request.dataFine().isAfter(request.dataInizio())) {
            throw new BusinessRuleException("DataFine deve essere successiva a DataInizio");
        }
        Course course = Course.builder()
                .codiceCorso(request.codiceCorso())
                .nome(request.nome())
                .dataInizio(request.dataInizio())
                .dataFine(request.dataFine())
                .costoOrario(request.costoOrario())
                .totaleOre(request.totaleOre())
                .online(request.online())
                .livello(request.livello() == null ? com.scuoladimusica.model.entity.Livello.PRINCIPIANTE : request.livello())
                .build();
        Course saved = courseRepository.save(course);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public CourseResponse getCourseByCode(String codiceCorso) {
        Course course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        return toResponse(course);
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getAllCourses() {
        return courseRepository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CourseResponse> getOnlineCourses() {
        return courseRepository.findByOnlineTrue().stream().map(this::toResponse).collect(Collectors.toList());
    }

    public CourseResponse updateCourse(String codiceCorso, CourseRequest request) {
        Course course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        if (!request.dataFine().isAfter(request.dataInizio())) {
            throw new BusinessRuleException("DataFine deve essere successiva a DataInizio");
        }
        course.setNome(request.nome());
        course.setDataInizio(request.dataInizio());
        course.setDataFine(request.dataFine());
        course.setCostoOrario(request.costoOrario());
        course.setTotaleOre(request.totaleOre());
        course.setOnline(request.online());
        course.setLivello(request.livello() == null ? course.getLivello() : request.livello());
        Course updated = courseRepository.save(course);
        return toResponse(updated);
    }

    public void deleteCourse(String codiceCorso) {
        Course course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        courseRepository.delete(course);
    }

    public LessonResponse addLesson(String codiceCorso, LessonRequest request) {
        Course course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        boolean exists = course.getLessons().stream().anyMatch(l -> l.getNumero() == request.numero());
        if (exists) {
            throw new DuplicateResourceException("Lezione già esistente per questo corso");
        }
        Lesson lesson = Lesson.builder()
                .course(course)
                .numero(request.numero())
                .data(request.data())
                .oraInizio(request.oraInizio())
                .durata(request.durata())
                .aula(request.aula())
                .argomento(request.argomento())
                .build();
        lessonRepository.save(lesson);
        course.getLessons().add(lesson);
        courseRepository.save(course);
        return new LessonResponse(lesson.getId(), lesson.getNumero(), lesson.getData(), lesson.getOraInizio(), lesson.getDurata(), lesson.getAula(), lesson.getArgomento());
    }

    public void addInstrumentToCourse(String codiceCorso, String codiceStrumento) {
        Course course = courseRepository.findByCodiceCorso(codiceCorso)
                .orElseThrow(() -> new ResourceNotFoundException("Corso non trovato"));
        var instrument = instrumentRepository.findByCodiceStrumento(codiceStrumento)
                .orElseThrow(() -> new ResourceNotFoundException("Strumento non trovato"));
        if (course.getInstruments().stream().anyMatch(i -> i.getCodiceStrumento().equals(codiceStrumento))) {
            throw new DuplicateResourceException("Strumento già associato al corso");
        }
        course.getInstruments().add(instrument);
        courseRepository.save(course);
    }

    private CourseResponse toResponse(Course c) {
        String nomeInsegnante = c.getTeacher() != null ? c.getTeacher().getNomeCompleto() : null;
        List<LessonResponse> lezioni = c.getLessons().stream().map(l -> new LessonResponse(
                l.getId(), l.getNumero(), l.getData(), l.getOraInizio(), l.getDurata(), l.getAula(), l.getArgomento()
        )).collect(Collectors.toList());
        return new CourseResponse(
                c.getId(),
                c.getCodiceCorso(),
                c.getNome(),
                c.getDataInizio(),
                c.getDataFine(),
                c.getCostoOrario(),
                c.getTotaleOre(),
                c.getCostoTotale(),
                c.getDurataGiorni(),
                c.isOnline(),
                c.getLivello(),
                nomeInsegnante,
                c.getEnrollments() == null ? 0 : c.getEnrollments().size(),
                lezioni
        );
    }
}
