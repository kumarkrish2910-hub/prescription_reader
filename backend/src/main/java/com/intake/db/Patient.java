package com.intake.db;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "patients")
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String initials;

    private String fullName;

    private Integer age;

    private String sex;   // "male" | "female"

    @Column(nullable = false)
    private Long createdBy;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public Patient() {}

    public Patient(String initials, String fullName, Integer age, String sex, Long createdBy) {
        this.initials = initials;
        this.fullName = fullName;
        this.age = age;
        this.sex = sex;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public String getInitials() { return initials; }
    public String getFullName() { return fullName; }
    public Integer getAge() { return age; }
    public String getSex() { return sex; }
    public Long getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
