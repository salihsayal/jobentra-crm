package com.jobentra.crm.controller;

import com.jobentra.crm.dto.CreateCertificateRequest;
import com.jobentra.crm.model.CandidateCertificate;
import com.jobentra.crm.service.CandidateCertificateService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/candidates/{candidateId}/certificates")
public class CandidateCertificateController {

    private final CandidateCertificateService certificateService;

    public CandidateCertificateController(CandidateCertificateService certificateService) {
        this.certificateService = certificateService;
    }

    @GetMapping
    public ResponseEntity<?> list(@PathVariable UUID candidateId) {
        try {
            List<CandidateCertificate> entries = certificateService.listCertificates(candidateId);
            return ResponseEntity.ok(entries);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> create(@PathVariable UUID candidateId,
                                    @Valid @RequestBody CreateCertificateRequest request) {
        try {
            CandidateCertificate entry = new CandidateCertificate();
            entry.setTitle(request.getTitle());
            if (request.getType() != null && !request.getType().isBlank()) {
                entry.setEntryType(normalizeType(request.getType()));
            }
            entry.setIssuer(request.getIssuer());
            entry.setIssueDate(request.getIssueDate());
            entry.setDescription(request.getDescription());
            entry.setDocumentId(request.getDocumentId());
            return ResponseEntity.ok(certificateService.createCertificate(candidateId, entry));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PutMapping("/{certificateId}")
    public ResponseEntity<?> update(@PathVariable UUID candidateId,
                                    @PathVariable UUID certificateId,
                                    @Valid @RequestBody CreateCertificateRequest request) {
        try {
            CandidateCertificate updated = new CandidateCertificate();
            updated.setTitle(request.getTitle());
            if (request.getType() != null && !request.getType().isBlank()) {
                updated.setEntryType(normalizeType(request.getType()));
            }
            updated.setIssuer(request.getIssuer());
            updated.setIssueDate(request.getIssueDate());
            updated.setDescription(request.getDescription());
            updated.setDocumentId(request.getDocumentId());
            return ResponseEntity.ok(certificateService.updateCertificate(candidateId, certificateId, updated));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{certificateId}")
    public ResponseEntity<?> delete(@PathVariable UUID candidateId, @PathVariable UUID certificateId) {
        try {
            certificateService.deleteCertificate(candidateId, certificateId);
            return ResponseEntity.noContent().build();
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    private String normalizeType(String type) {
        String upper = type.trim().toUpperCase();
        return switch (upper) {
            case "CERTIFICATE", "OTHER" -> upper;
            default -> "OTHER";
        };
    }
}
