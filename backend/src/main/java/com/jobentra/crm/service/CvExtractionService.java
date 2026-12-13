package com.jobentra.crm.service;

import com.jobentra.crm.model.Candidate;
import com.jobentra.crm.model.CandidateCertificate;
import com.jobentra.crm.model.CandidateDocument;
import com.jobentra.crm.model.CandidateWorkExperience;
import com.jobentra.crm.repository.CandidateCertificateRepository;
import com.jobentra.crm.repository.CandidateDocumentRepository;
import com.jobentra.crm.repository.CandidateRepository;
import com.jobentra.crm.repository.CandidateWorkExperienceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class CvExtractionService {

    private static final Logger log = LoggerFactory.getLogger(CvExtractionService.class);

    private static final int MAX_SKILLS = 50;

    private final CandidateDocumentRepository documentRepository;
    private final CandidateRepository candidateRepository;
    private final CandidateWorkExperienceRepository workExperienceRepository;
    private final CandidateCertificateRepository certificateRepository;
    private final AiServiceClient aiServiceClient;
    private final Path basePath;

    public CvExtractionService(CandidateDocumentRepository documentRepository,
                               CandidateRepository candidateRepository,
                               CandidateWorkExperienceRepository workExperienceRepository,
                               CandidateCertificateRepository certificateRepository,
                               AiServiceClient aiServiceClient,
                               @Value("${candidate.files.path:/data/candidates}") String basePath) {
        this.documentRepository = documentRepository;
        this.candidateRepository = candidateRepository;
        this.workExperienceRepository = workExperienceRepository;
        this.certificateRepository = certificateRepository;
        this.aiServiceClient = aiServiceClient;
        this.basePath = Paths.get(basePath);
    }

    @Async("cvExtractionExecutor")
    public void processDocument(UUID candidateId, UUID documentId) {
        CandidateDocument doc = documentRepository.findById(documentId).orElse(null);
        if (doc == null) {
            log.warn("CV extraction skipped: document {} not found", documentId);
            return;
        }

        doc.setExtractionStatus("PROCESSING");
        documentRepository.save(doc);

        try {
            Path filePath = basePath.resolve(candidateId.toString()).resolve(doc.getFilename());
            if (!Files.exists(filePath)) {
                throw new RuntimeException("File not found on disk: " + filePath);
            }
            byte[] fileBytes = Files.readAllBytes(filePath);

            if ("CERTIFICATE".equalsIgnoreCase(doc.getCategory())) {
                processCertificateDocument(candidateId, doc, fileBytes);
            } else if ("CV".equalsIgnoreCase(doc.getCategory())) {
                processCvDocument(candidateId, doc, fileBytes);
            } else {
                doc.setExtractionStatus("NONE");
                documentRepository.save(doc);
                return;
            }

            doc.setExtractionStatus("DONE");
            documentRepository.save(doc);
        } catch (Exception e) {
            log.error("CV extraction failed for candidate {} document {}: {}",
                    candidateId, documentId, e.getMessage());
            try {
                doc.setExtractionStatus("FAILED");
                documentRepository.save(doc);
            } catch (Exception saveEx) {
                log.error("Could not mark document {} as FAILED: {}", documentId, saveEx.getMessage());
            }
        }
    }

    private void processCvDocument(UUID candidateId, CandidateDocument doc, byte[] fileBytes) {
        Map<String, Object> result = aiServiceClient.extractCv(
                fileBytes, doc.getOriginalFilename(), candidateId.toString());

        List<String> skills = asStringList(result.get("skills"));
        List<Map<String, Object>> history = asMapList(result.get("history"));
        if (history.isEmpty()) {
            history = asMapList(result.get("workExperience"));
        }

        if (!skills.isEmpty()) {
            mergeSkills(candidateId, skills);
        }

        int appended = appendWorkExperiences(candidateId, history);
        log.info("CV extraction done for candidate {}: {} skills merged, {} history entries appended",
                candidateId, skills.size(), appended);
    }

    private void processCertificateDocument(UUID candidateId, CandidateDocument doc, byte[] fileBytes) {
        Map<String, Object> result = aiServiceClient.extractCertificate(
                fileBytes, doc.getOriginalFilename(), candidateId.toString());

        String title = asString(result.get("title"));
        if (title.isBlank()) {
            title = doc.getOriginalFilename() != null && !doc.getOriginalFilename().isBlank()
                    ? doc.getOriginalFilename() : "Dokument";
        }
        String entryType = normalizeCertificateType(asString(result.get("type")));

        CandidateCertificate certificate = certificateRepository.findByDocumentId(doc.getId())
                .orElseGet(CandidateCertificate::new);
        certificate.setCandidateId(candidateId);
        certificate.setDocumentId(doc.getId());
        certificate.setTitle(title);
        certificate.setEntryType(entryType);
        certificate.setIssuer(blankToNull(asString(result.get("issuer"))));
        certificate.setIssueDate(blankToNull(asString(result.get("issueDate"))));
        certificate.setDescription(blankToNull(asString(result.get("description"))));
        certificateRepository.save(certificate);

        log.info("Certificate extraction done for candidate {} document {}: title={} type={}",
                candidateId, doc.getId(), title, entryType);
    }

    private static String normalizeCertificateType(String type) {
        String upper = type.toUpperCase();
        return switch (upper) {
            case "CERTIFICATE", "OTHER" -> upper;
            default -> "OTHER";
        };
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private void mergeSkills(UUID candidateId, List<String> newSkills) {
        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new RuntimeException("Candidate not found: " + candidateId));

        Set<String> merged = new LinkedHashSet<>();
        if (candidate.getSkills() != null) {
            Arrays.stream(candidate.getSkills().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .forEach(s -> merged.add(s));
        }
        for (String skill : newSkills) {
            String trimmed = skill.trim();
            if (trimmed.isEmpty()) continue;
            boolean duplicate = merged.stream().anyMatch(existing ->
                    existing.equalsIgnoreCase(trimmed));
            if (!duplicate && merged.size() < MAX_SKILLS) {
                merged.add(trimmed);
            }
        }

        candidate.setSkills(String.join(", ", merged));
        candidateRepository.save(candidate);
    }

    private int appendWorkExperiences(UUID candidateId, List<Map<String, Object>> entries) {
        List<CandidateWorkExperience> existing = workExperienceRepository
                .findByCandidateIdOrderByCreatedAtDesc(candidateId);

        int appended = 0;
        for (Map<String, Object> entry : entries) {
            String jobTitle = asString(entry.get("jobTitle"));
            String company = asString(entry.get("company"));
            String sector = asString(entry.get("sector"));
            String startDate = asString(entry.get("startDate"));
            String endDate = asString(entry.get("endDate"));
            String description = asString(entry.get("description"));
            String entryType = normalizeType(asString(entry.get("type")));

            if (jobTitle.isBlank()) continue;

            boolean duplicate = existing.stream().anyMatch(e ->
                    jobTitle.equalsIgnoreCase(e.getJobTitle())
                            && entryType.equalsIgnoreCase(e.getEntryType())
                            && (company == null || company.isBlank() || company.equalsIgnoreCase(
                                    e.getCompany() == null ? "" : e.getCompany()))
                            && (startDate == null || startDate.isBlank() || startDate.equalsIgnoreCase(
                                    e.getStartDate() == null ? "" : e.getStartDate())));
            if (duplicate) continue;

            CandidateWorkExperience we = new CandidateWorkExperience();
            we.setCandidateId(candidateId);
            we.setJobTitle(jobTitle);
            we.setEntryType(entryType);
            we.setCompany(company.isBlank() ? null : company);
            we.setSector(normalizeSector(sector));
            we.setStartDate(startDate.isBlank() ? null : startDate);
            we.setEndDate(endDate.isBlank() ? null : endDate);
            we.setDescription(description.isBlank() ? null : description);
            workExperienceRepository.save(we);
            appended++;
        }
        return appended;
    }

    private static String normalizeType(String type) {
        String upper = type.toUpperCase();
        return switch (upper) {
            case "WORK", "EDUCATION", "OTHER" -> upper;
            default -> "WORK";
        };
    }

    private static String normalizeSector(String sector) {
        if (sector == null || sector.isBlank()) return null;
        String trimmed = sector.trim();
        if (trimmed.length() > 60) trimmed = trimmed.substring(0, 60);
        return trimmed;
    }

    private static String asString(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    @SuppressWarnings("unchecked")
    private static List<String> asStringList(Object value) {
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object item : list) {
                String s = asString(item);
                if (!s.isEmpty()) result.add(s);
            }
            return result;
        }
        return List.of();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> asMapList(Object value) {
        if (value instanceof List<?> list) {
            List<Map<String, Object>> result = new ArrayList<>();
            for (Object item : list) {
                if (item instanceof Map) {
                    result.add((Map<String, Object>) item);
                }
            }
            return result;
        }
        return List.of();
    }
}
