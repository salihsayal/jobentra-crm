package com.jobentra.crm.config;

import com.jobentra.crm.model.Candidate;
import com.jobentra.crm.repository.CandidateRepository;
import com.jobentra.crm.service.CandidateService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class RefNumberInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(RefNumberInitializer.class);

    private final CandidateRepository candidateRepository;
    private final JdbcTemplate jdbcTemplate;

    public RefNumberInitializer(CandidateRepository candidateRepository, JdbcTemplate jdbcTemplate) {
        this.candidateRepository = candidateRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            jdbcTemplate.execute(
                    "CREATE UNIQUE INDEX IF NOT EXISTS idx_candidates_ref_number ON candidates (ref_number)");
        } catch (Exception e) {
            log.warn("Could not create unique index on candidates.ref_number: {}", e.getMessage());
        }

        List<Candidate> missing = candidateRepository.findByRefNumberIsNullOrderByCreatedAtAsc();
        if (missing.isEmpty()) {
            return;
        }

        Integer max = candidateRepository.findMaxRefNumber();
        int next = Math.max(CandidateService.REF_NUMBER_START, (max == null ? 0 : max) + 1);
        for (Candidate candidate : missing) {
            candidate.setRefNumber(next++);
        }
        candidateRepository.saveAll(missing);
        log.info("Backfilled ref numbers for {} candidate(s), continuing at {}", missing.size(), next);
    }
}
