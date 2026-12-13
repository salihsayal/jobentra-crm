package com.jobentra.crm.dto;

import jakarta.validation.constraints.NotBlank;

public class CreateWorkExperienceRequest {

    @NotBlank
    private String jobTitle;

    private String type;

    private String company;

    private String sector;

    private String startDate;

    private String endDate;

    private String description;

    public String getJobTitle() { return jobTitle; }
    public void setJobTitle(String jobTitle) { this.jobTitle = jobTitle; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }

    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }

    public String getStartDate() { return startDate; }
    public void setStartDate(String startDate) { this.startDate = startDate; }

    public String getEndDate() { return endDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
