package com.jobentra.crm.repository;

import com.jobentra.crm.model.CandidateCertificate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CandidateCertificateRepository extends JpaRepository<CandidateCertificate, UUID> {
    List<CandidateCertificate> findByCandidateIdOrderByCreatedAtDesc(UUID candidateId);
    Optional<CandidateCertificate> findByDocumentId(UUID documentId);
}
