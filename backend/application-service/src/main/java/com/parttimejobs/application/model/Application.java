package com.parttimejobs.application.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * application-service owns the applications table and keeps a snapshot of the
 * job and both people involved. No cross-schema foreign keys, and listing
 * applications never needs a join to job-service.
 */
@Entity
@Table(
        name = "applications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_application_job_applicant",
                columnNames = {"job_id", "applicant_id"})
)
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "job_id", nullable = false)
    private Long jobId;

    @Column(name = "job_title", nullable = false)
    private String jobTitle;

    @Column(name = "job_company", nullable = false)
    private String jobCompany;

    @Column(name = "poster_id")
    private Long posterId;

    @Column(name = "poster_name")
    private String posterName;

    @Column(name = "poster_email")
    private String posterEmail;

    @Column(name = "applicant_id")
    private Long applicantId;

    @Column(name = "applicant_name", nullable = false)
    private String applicantName;

    @Column(nullable = false)
    private String email;

    private String phone;

    @Column(length = 2000)
    private String message;

    // Profile snapshot captured from auth-service at apply time.
    @Column(name = "applicant_city", length = 80)
    private String applicantCity;

    @Column(name = "applicant_education", length = 200)
    private String applicantEducation;

    @Column(name = "applicant_skills", length = 1000)
    private String applicantSkills;

    @Column(name = "applicant_experience", length = 1000)
    private String applicantExperience;

    @Column(name = "applicant_availability", length = 120)
    private String applicantAvailability;

    @Column(name = "applicant_about", length = 1500)
    private String applicantAbout;

    @OneToMany(mappedBy = "application", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ApplicationCertificate> certificates = new ArrayList<>();

    @Column(nullable = false)
    private String status = "PENDING";

    @Column(nullable = false, updatable = false)
    private Instant appliedAt = Instant.now();

    public Long getId() {
        return id;
    }

    public Long getJobId() {
        return jobId;
    }

    public void setJobId(Long jobId) {
        this.jobId = jobId;
    }

    public String getJobTitle() {
        return jobTitle;
    }

    public void setJobTitle(String jobTitle) {
        this.jobTitle = jobTitle;
    }

    public String getJobCompany() {
        return jobCompany;
    }

    public void setJobCompany(String jobCompany) {
        this.jobCompany = jobCompany;
    }

    public Long getPosterId() {
        return posterId;
    }

    public void setPosterId(Long posterId) {
        this.posterId = posterId;
    }

    public String getPosterName() {
        return posterName;
    }

    public void setPosterName(String posterName) {
        this.posterName = posterName;
    }

    public String getPosterEmail() {
        return posterEmail;
    }

    public void setPosterEmail(String posterEmail) {
        this.posterEmail = posterEmail;
    }

    public Long getApplicantId() {
        return applicantId;
    }

    public void setApplicantId(Long applicantId) {
        this.applicantId = applicantId;
    }

    public String getApplicantName() {
        return applicantName;
    }

    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getApplicantCity() {
        return applicantCity;
    }

    public void setApplicantCity(String applicantCity) {
        this.applicantCity = applicantCity;
    }

    public String getApplicantEducation() {
        return applicantEducation;
    }

    public void setApplicantEducation(String applicantEducation) {
        this.applicantEducation = applicantEducation;
    }

    public String getApplicantSkills() {
        return applicantSkills;
    }

    public void setApplicantSkills(String applicantSkills) {
        this.applicantSkills = applicantSkills;
    }

    public String getApplicantExperience() {
        return applicantExperience;
    }

    public void setApplicantExperience(String applicantExperience) {
        this.applicantExperience = applicantExperience;
    }

    public String getApplicantAvailability() {
        return applicantAvailability;
    }

    public void setApplicantAvailability(String applicantAvailability) {
        this.applicantAvailability = applicantAvailability;
    }

    public String getApplicantAbout() {
        return applicantAbout;
    }

    public void setApplicantAbout(String applicantAbout) {
        this.applicantAbout = applicantAbout;
    }

    public List<ApplicationCertificate> getCertificates() {
        return certificates;
    }

    public void addCertificate(ApplicationCertificate certificate) {
        certificate.setApplication(this);
        certificates.add(certificate);
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getAppliedAt() {
        return appliedAt;
    }
}
