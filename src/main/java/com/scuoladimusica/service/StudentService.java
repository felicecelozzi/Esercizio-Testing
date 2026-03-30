package com.scuoladimusica.service;

import com.scuoladimusica.exception.DuplicateResourceException;
import com.scuoladimusica.exception.ResourceNotFoundException;
import com.scuoladimusica.model.dto.request.StudentRequest;
import com.scuoladimusica.model.dto.response.StudentReportResponse;
import com.scuoladimusica.model.dto.response.StudentResponse;
import com.scuoladimusica.model.entity.Livello;
import com.scuoladimusica.model.entity.Student;
import com.scuoladimusica.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class StudentService {

    @Autowired
    private StudentRepository studentRepository;

    /**
     * TODO: Creare un nuovo studente a partire dalla request.
     *
     * Requisiti: - Verificare che non esista già uno studente con la stessa
     * matricola (altrimenti DuplicateResourceException) - Verificare che non
     * esista già uno studente con lo stesso CF (altrimenti
     * DuplicateResourceException) - Se il livello nella request è null, usare
     * PRINCIPIANTE come default - Salvare lo studente nel database - Restituire
     * la response mappata dall'entity salvata
     *
     * Eccezioni da usare: DuplicateResourceException
     */
    public StudentResponse createStudent(StudentRequest request) {
        if (studentRepository.existsByMatricola(request.matricola())) {
            throw new DuplicateResourceException("Matricola già esistente");
        }
        if (studentRepository.existsByCf(request.cf())) {
            throw new DuplicateResourceException("Codice fiscale già esistente");
        }
        Livello livello = request.livello() == null ? Livello.PRINCIPIANTE : request.livello();
        Student student = Student.builder()
                .matricola(request.matricola())
                .cf(request.cf())
                .nome(request.nome())
                .cognome(request.cognome())
                .dataNascita(request.dataNascita())
                .telefono(request.telefono())
                .livello(livello)
                .build();
        Student saved = studentRepository.save(student);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public StudentResponse getStudentByMatricola(String matricola) {
        Student student = studentRepository.findByMatricola(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Studente non trovato"));
        return toResponse(student);
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getAllStudents() {
        return studentRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<StudentResponse> getStudentsByLivello(Livello livello) {
        return studentRepository.findByLivello(livello).stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public StudentResponse updateStudent(String matricola, StudentRequest request) {
        Student student = studentRepository.findByMatricola(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Studente non trovato"));
        student.setNome(request.nome());
        student.setCognome(request.cognome());
        student.setTelefono(request.telefono());
        student.setLivello(request.livello() == null ? student.getLivello() : request.livello());
        Student updated = studentRepository.save(student);
        return toResponse(updated);
    }

    public void deleteStudent(String matricola) {
        Student student = studentRepository.findByMatricola(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Studente non trovato"));
        studentRepository.delete(student);
    }

    @Transactional(readOnly = true)
    public StudentReportResponse getStudentReport(String matricola) {
        Student student = studentRepository.findByMatricola(matricola)
                .orElseThrow(() -> new ResourceNotFoundException("Studente non trovato"));
        List<String> corsi = student.getEnrollments().stream()
                .map(e -> e.getCourse().getNome())
                .collect(Collectors.toList());
        return new StudentReportResponse(
                student.getNomeCompleto(),
                student.getLivello(),
                student.getNumeroCorsiFrequentati(),
                student.getMediaVoti(),
                corsi
        );
    }

    private StudentResponse toResponse(Student s) {
        return new StudentResponse(
                s.getId(),
                s.getMatricola(),
                s.getCf(),
                s.getNome(),
                s.getCognome(),
                s.getNomeCompleto(),
                s.getDataNascita(),
                s.getTelefono(),
                s.getLivello(),
                s.getNumeroCorsiFrequentati(),
                s.getMediaVoti()
        );
    }
}
