package com.jobentra.crm.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobentra.crm.config.JwtUtil;
import com.jobentra.crm.model.CandidateCertificate;
import com.jobentra.crm.service.CandidateCertificateService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(CandidateCertificateController.class)
@AutoConfigureMockMvc(addFilters = false)
@WithMockUser
class CandidateCertificateControllerTest {

    @MockBean
    private JwtUtil jwtUtil;

    @MockBean
    private CandidateCertificateService certificateService;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private final UUID candidateId = UUID.randomUUID();
    private final UUID certificateId = UUID.randomUUID();

    @Test
    void list_shouldReturnEntries() throws Exception {
        CandidateCertificate entry = buildEntry();
        when(certificateService.listCertificates(candidateId)).thenReturn(List.of(entry));

        mockMvc.perform(get("/api/candidates/{candidateId}/certificates", candidateId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Führerschein Klasse B"))
                .andExpect(jsonPath("$[0].entryType").value("CERTIFICATE"));
    }

    @Test
    void create_shouldReturnEntry_whenValid() throws Exception {
        when(certificateService.createCertificate(eq(candidateId), any(CandidateCertificate.class)))
                .thenReturn(buildEntry());

        String body = objectMapper.writeValueAsString(Map.of(
                "title", "Führerschein Klasse B",
                "type", "CERTIFICATE",
                "issuer", "Landratsamt Musterstadt",
                "issueDate", "05.2019"
        ));

        mockMvc.perform(post("/api/candidates/{candidateId}/certificates", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Führerschein Klasse B"))
                .andExpect(jsonPath("$.issuer").value("Landratsamt Musterstadt"));
    }

    @Test
    void create_shouldReturnBadRequest_whenMissingTitle() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("type", "CERTIFICATE"));

        mockMvc.perform(post("/api/candidates/{candidateId}/certificates", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void create_shouldReturnBadRequest_whenCandidateNotFound() throws Exception {
        when(certificateService.createCertificate(eq(candidateId), any(CandidateCertificate.class)))
                .thenThrow(new RuntimeException("Candidate not found: " + candidateId));

        String body = objectMapper.writeValueAsString(Map.of("title", "Führerschein Klasse B"));

        mockMvc.perform(post("/api/candidates/{candidateId}/certificates", candidateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Candidate not found: " + candidateId));
    }

    @Test
    void update_shouldReturnUpdatedEntry_whenValid() throws Exception {
        CandidateCertificate updated = buildEntry();
        updated.setTitle("Führerschein Klasse B und BE");
        when(certificateService.updateCertificate(eq(candidateId), eq(certificateId), any(CandidateCertificate.class)))
                .thenReturn(updated);

        String body = objectMapper.writeValueAsString(Map.of(
                "title", "Führerschein Klasse B und BE",
                "type", "CERTIFICATE"
        ));

        mockMvc.perform(put("/api/candidates/{candidateId}/certificates/{certificateId}", candidateId, certificateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Führerschein Klasse B und BE"));
    }

    @Test
    void update_shouldReturnBadRequest_whenNotOwned() throws Exception {
        when(certificateService.updateCertificate(eq(candidateId), eq(certificateId), any(CandidateCertificate.class)))
                .thenThrow(new RuntimeException("Certificate entry does not belong to candidate"));

        String body = objectMapper.writeValueAsString(Map.of("title", "Führerschein Klasse B"));

        mockMvc.perform(put("/api/candidates/{candidateId}/certificates/{certificateId}", candidateId, certificateId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Certificate entry does not belong to candidate"));
    }

    @Test
    void delete_shouldReturnNoContent() throws Exception {
        doNothing().when(certificateService).deleteCertificate(candidateId, certificateId);

        mockMvc.perform(delete("/api/candidates/{candidateId}/certificates/{certificateId}", candidateId, certificateId))
                .andExpect(status().isNoContent());

        verify(certificateService).deleteCertificate(candidateId, certificateId);
    }

    private CandidateCertificate buildEntry() {
        CandidateCertificate entry = new CandidateCertificate();
        entry.setId(certificateId);
        entry.setCandidateId(candidateId);
        entry.setTitle("Führerschein Klasse B");
        entry.setEntryType("CERTIFICATE");
        entry.setIssuer("Landratsamt Musterstadt");
        entry.setIssueDate("05.2019");
        return entry;
    }
}
