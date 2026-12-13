package com.jobentra.crm.service;

import com.jobentra.crm.model.CandidateCertificate;
import com.jobentra.crm.repository.CandidateCertificateRepository;
import com.jobentra.crm.repository.CandidateRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CandidateCertificateService {

    private final CandidateCertificateRepository certificateRepository;
    private final CandidateRepository candidateRepository;

    public CandidateCertificateService(CandidateCertificateRepository certificateRepository,
                                       CandidateRepository candidateRepository) {
        this.certificateRepository = certificateRepository;
        this.candidateRepository = candidateRepository;
    }

    public List<CandidateCertificate> listCertificates(UUID candidateId) {
        return certificateRepository.findByCandidateIdOrderByCreatedAtDesc(candidateId);
    }

    public CandidateCertificate createCertificate(UUID candidateId, CandidateCertificate entry) {
        candidateRepository.findById(candidateId)
                .orElseThrow(() -> new RuntimeException("Candidate not found: " + candidateId));
        entry.setCandidateId(candidateId);
        return certificateRepository.save(entry);
    }

    public CandidateCertificate updateCertificate(UUID candidateId, UUID certificateId, CandidateCertificate updated) {
        CandidateCertificate existing = findOwned(candidateId, certificateId);
        existing.setTitle(updated.getTitle());
        existing.setEntryType(updated.getEntryType());
        existing.setIssuer(updated.getIssuer());
        existing.setIssueDate(updated.getIssueDate());
        existing.setDescription(updated.getDescription());
        existing.setDocumentId(updated.getDocumentId());
        return certificateRepository.save(existing);
    }

    public void deleteCertificate(UUID candidateId, UUID certificateId) {
        CandidateCertificate existing = findOwned(candidateId, certificateId);
        certificateRepository.delete(existing);
    }

    private CandidateCertificate findOwned(UUID candidateId, UUID certificateId) {
        CandidateCertificate entry = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new RuntimeException("Certificate entry not found: " + certificateId));
        if (!entry.getCandidateId().equals(candidateId)) {
            throw new RuntimeException("Certificate entry does not belong to candidate");
        }
        return entry;
    }
}
