package com.scuoladimusica.service;

import com.scuoladimusica.exception.BusinessRuleException;
import com.scuoladimusica.exception.DuplicateResourceException;
import com.scuoladimusica.exception.ResourceNotFoundException;
import com.scuoladimusica.model.dto.request.InstrumentRequest;
import com.scuoladimusica.model.dto.response.InstrumentResponse;
import com.scuoladimusica.model.dto.response.LoanResponse;
import com.scuoladimusica.model.entity.Instrument;
import com.scuoladimusica.model.entity.Loan;
import com.scuoladimusica.model.entity.Student;
import com.scuoladimusica.repository.InstrumentRepository;
import com.scuoladimusica.repository.LoanRepository;
import com.scuoladimusica.repository.StudentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class InstrumentService {

    @Autowired
    private InstrumentRepository instrumentRepository;

    @Autowired
    private LoanRepository loanRepository;

    @Autowired
    private StudentRepository studentRepository;

    public InstrumentResponse createInstrument(InstrumentRequest request) {
        if (instrumentRepository.existsByCodiceStrumento(request.codiceStrumento())) {
            throw new DuplicateResourceException("Codice strumento già esistente");
        }
        Instrument instrument = Instrument.builder()
                .codiceStrumento(request.codiceStrumento())
                .nome(request.nome())
                .tipoStrumento(request.tipoStrumento())
                .marca(request.marca())
                .annoProduzione(request.annoProduzione())
                .build();
        Instrument saved = instrumentRepository.save(instrument);
        return toResponse(saved, isAvailable(saved));
    }

    @Transactional(readOnly = true)
    public InstrumentResponse getInstrumentByCode(String codiceStrumento) {
        Instrument instrument = instrumentRepository.findByCodiceStrumento(codiceStrumento)
                .orElseThrow(() -> new ResourceNotFoundException("Strumento non trovato"));
        return toResponse(instrument, isAvailable(instrument));
    }

    @Transactional(readOnly = true)
    public List<InstrumentResponse> getAllInstruments() {
        return instrumentRepository.findAll().stream()
                .map(i -> toResponse(i, isAvailable(i)))
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<InstrumentResponse> getAvailableInstruments() {
        return instrumentRepository.findAvailable().stream()
                .map(i -> toResponse(i, true))
                .collect(Collectors.toList());
    }

    public LoanResponse loanToStudent(String codiceStrumento, String matricolaStudente, LocalDate dataInizio) {
        Instrument instrument = instrumentRepository.findByCodiceStrumento(codiceStrumento)
                .orElseThrow(() -> new ResourceNotFoundException("Strumento non trovato"));
        Student student = studentRepository.findByMatricola(matricolaStudente)
                .orElseThrow(() -> new ResourceNotFoundException("Studente non trovato"));
        if (!isAvailable(instrument)) {
            throw new BusinessRuleException("Strumento non disponibile");
        }
        Loan loan = Loan.builder()
                .instrument(instrument)
                .student(student)
                .dataInizio(dataInizio)
                .dataFine(null)
                .build();
        Loan saved = loanRepository.save(loan);
        return toLoanResponse(saved);
    }

    public LoanResponse returnInstrument(String codiceStrumento, LocalDate dataFine) {
        Instrument instrument = instrumentRepository.findByCodiceStrumento(codiceStrumento)
                .orElseThrow(() -> new ResourceNotFoundException("Strumento non trovato"));
        Loan loan = loanRepository.findByInstrumentIdAndDataFineIsNull(instrument.getId())
                .orElseThrow(() -> new BusinessRuleException("Nessun prestito attivo per questo strumento"));
        if (dataFine.isBefore(loan.getDataInizio())) {
            throw new BusinessRuleException("DataFine non può essere precedente a DataInizio");
        }
        loan.setDataFine(dataFine);
        Loan updated = loanRepository.save(loan);
        return toLoanResponse(updated);
    }

    private boolean isAvailable(Instrument instrument) {
        return !loanRepository.existsByInstrumentIdAndDataFineIsNull(instrument.getId());
    }

    private InstrumentResponse toResponse(Instrument instrument, boolean disponibile) {
        return new InstrumentResponse(
                instrument.getId(),
                instrument.getCodiceStrumento(),
                instrument.getNome(),
                instrument.getTipoStrumento(),
                instrument.getMarca(),
                instrument.getAnnoProduzione(),
                disponibile
        );
    }

    private LoanResponse toLoanResponse(Loan loan) {
        return new LoanResponse(
                loan.getId(),
                loan.getInstrument().getCodiceStrumento(),
                loan.getInstrument().getNome(),
                loan.getStudent().getMatricola(),
                loan.getStudent().getNomeCompleto(),
                loan.getDataInizio(),
                loan.getDataFine()
        );
    }
}
