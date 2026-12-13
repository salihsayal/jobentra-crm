package com.jobentra.crm.service;

import com.jobentra.crm.model.Candidate;
import com.jobentra.crm.model.CandidateCertificate;
import com.jobentra.crm.repository.CandidateCertificateRepository;
import com.jobentra.crm.repository.CandidateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CandidateCertificateServiceTest {

    @Mock
    private CandidateCertificateRepository certificateRepository;

    @Mock
    private CandidateRepository candidateRepository;

    @InjectMocks
    private CandidateCertificateService certificateService;

    private UUID candidateId;
    private UUID certificateId;
    private Candidate candidate;
    private CandidateCertificate entry;

    @BeforeEach
    void setUp() {
        candidateId = UUID.randomUUID();
        certificateId = UUID.randomUUID();

        candidate = new Candidate();
        candidate.setId(candidateId);
        candidate.setFirstName("Alice");
        candidate.setLastName("Johnson");
        candidate.setEmail("alice@example.com");

        entry = new CandidateCertificate();
        entry.setId(certificateId);
        entry.setCandidateId(candidateId);
        entry.setTitle("Führerschein Klasse B");
        entry.setEntryType("CERTIFICATE");
        entry.setIssuer("Landratsamt Musterstadt");
        entry.setIssueDate("05.2019");
    }

    @Test
    void listCertificates_shouldReturnEntries() {
        when(certificateRepository.findByCandidateIdOrderByCreatedAtDesc(candidateId))
                .thenReturn(List.of(entry));

        List<CandidateCertificate> result = certificateService.listCertificates(candidateId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getTitle()).isEqualTo("Führerschein Klasse B");
    }

    @Test
    void createCertificate_shouldSave_whenCandidateExists() {
        when(candidateRepository.findById(candidateId)).thenReturn(Optional.of(candidate));
        when(certificateRepository.save(any(CandidateCertificate.class))).thenReturn(entry);

        CandidateCertificate result = certificateService.createCertificate(candidateId, entry);

        assertThat(result.getCandidateId()).isEqualTo(candidateId);
        verify(certificateRepository).save(entry);
    }

    @Test
    void createCertificate_shouldThrow_whenCandidateNotFound() {
        when(candidateRepository.findById(candidateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> certificateService.createCertificate(candidateId, entry))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Candidate not found");

        verify(certificateRepository, never()).save(any());
    }

    @Test
    void updateCertificate_shouldUpdate_whenOwned() {
        CandidateCertificate updated = new CandidateCertificate();
        updated.setTitle("Führerschein Klasse B und BE");
        updated.setEntryType("CERTIFICATE");
        updated.setIssuer("Landratsamt Musterstadt");
        updated.setIssueDate("05.2019");

        when(certificateRepository.findById(certificateId)).thenReturn(Optional.of(entry));
        when(certificateRepository.save(entry)).thenReturn(entry);

        CandidateCertificate result = certificateService.updateCertificate(candidateId, certificateId, updated);

        assertThat(result.getTitle()).isEqualTo("Führerschein Klasse B und BE");
        verify(certificateRepository).save(entry);
    }

    @Test
    void updateCertificate_shouldThrow_whenNotOwned() {
        CandidateCertificate other = new CandidateCertificate();
        other.setId(certificateId);
        other.setCandidateId(UUID.randomUUID());

        when(certificateRepository.findById(certificateId)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> certificateService.updateCertificate(candidateId, certificateId, entry))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("does not belong to candidate");

        verify(certificateRepository, never()).save(any());
    }

    @Test
    void deleteCertificate_shouldDelete_whenOwned() {
        when(certificateRepository.findById(certificateId)).thenReturn(Optional.of(entry));
        doNothing().when(certificateRepository).delete(entry);

        certificateService.deleteCertificate(candidateId, certificateId);

        verify(certificateRepository).delete(entry);
    }

    @Test
    void deleteCertificate_shouldThrow_whenNotFound() {
        when(certificateRepository.findById(certificateId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> certificateService.deleteCertificate(candidateId, certificateId))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("not found");

        verify(certificateRepository, never()).delete(any());
    }
}
