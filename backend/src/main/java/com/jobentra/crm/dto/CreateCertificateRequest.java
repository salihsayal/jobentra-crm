package com.jobentra.crm.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

public class CreateCertificateRequest {

    @NotBlank
    private String title;

    private String type;

    private String issuer;

    private String issueDate;

    private String description;

    private UUID documentId;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) { this.issuer = issuer; }

    public String getIssueDate() { return issueDate; }
    public void setIssueDate(String issueDate) { this.issueDate = issueDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public UUID getDocumentId() { return documentId; }
    public void setDocumentId(UUID documentId) { this.documentId = documentId; }
}
