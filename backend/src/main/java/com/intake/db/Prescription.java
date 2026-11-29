package com.intake.db;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "prescriptions")
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long patientId;

    /** e.g. "D01" for seed docs, or "UPL-000003" for uploaded ones. */
    @Column(nullable = false, unique = true)
    private String documentId;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private Status status;

    @Column(nullable = false)
    private Long uploadedBy;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public enum Status { PENDING, EXTRACTED, REVIEWED }

    public Prescription() {}

    public Prescription(Long patientId, String documentId, Status status, Long uploadedBy) {
        this.patientId = patientId;
        this.documentId = documentId;
        this.status = status;
        this.uploadedBy = uploadedBy;
    }

    public Long getId() { return id; }
    public Long getPatientId() { return patientId; }
    public String getDocumentId() { return documentId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Long getUploadedBy() { return uploadedBy; }
    public Instant getCreatedAt() { return createdAt; }
}
