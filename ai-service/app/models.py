from pydantic import BaseModel, Field


class MemberData(BaseModel):
    memberId: str = ""
    firstName: str = ""
    lastName: str = ""
    email: str = ""
    phone: str = ""
    status: str = ""
    notes: str = ""


class WorkExperienceItem(BaseModel):
    type: str = "work"
    jobTitle: str = ""
    company: str = ""
    sector: str = ""
    startDate: str = ""
    endDate: str = ""
    description: str = ""


class ExtractionResult(BaseModel):
    skills: list[str] = Field(default_factory=list)
    history: list[WorkExperienceItem] = Field(default_factory=list)
    workExperience: list[WorkExperienceItem] = Field(default_factory=list)


class CertificateExtractionResult(BaseModel):
    title: str = ""
    type: str = "other"
    issuer: str = ""
    issueDate: str = ""
    description: str = ""


class CertificateItem(BaseModel):
    title: str = ""
    type: str = "certificate"
    issuer: str = ""
    issueDate: str = ""


class ProfilePdfData(BaseModel):
    refNumber: int = 0
    city: str = ""
    job: str = ""
    fileName: str = "Kandidaten-Profil.pdf"
    skills: list[str] = Field(default_factory=list)
    workExperience: list[WorkExperienceItem] = Field(default_factory=list)
    certificates: list[CertificateItem] = Field(default_factory=list)
