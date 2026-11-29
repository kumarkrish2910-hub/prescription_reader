package com.intake.api;

import com.intake.db.Patient;
import com.intake.db.PatientRepository;
import com.intake.db.User;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientRepository patients;
    private final CurrentUser currentUser;

    public PatientController(PatientRepository patients, CurrentUser currentUser) {
        this.patients = patients;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<PatientDto> list(HttpServletRequest req) {
        currentUser.require(req);   // either role
        return patients.findAllByOrderByCreatedAtDesc().stream()
                .map(PatientDto::from).toList();
    }

    @PostMapping
    public PatientDto create(HttpServletRequest req, @RequestBody CreatePatient body) {
        User me = currentUser.requireRole(req, User.Role.COMPOUNDER);
        if (body.initials() == null || body.initials().isBlank()) {
            throw new ResponseStatusException(BAD_REQUEST, "initials required");
        }
        Patient p = patients.save(new Patient(
                body.initials().toUpperCase(),
                body.fullName(),
                body.age(),
                body.sex(),
                me.getId()
        ));
        return PatientDto.from(p);
    }

    public record CreatePatient(
            String initials,
            String fullName,
            Integer age,
            String sex) {}

    public record PatientDto(
            Long id,
            String initials,
            String fullName,
            Integer age,
            String sex,
            Long createdBy,
            Instant createdAt) {
        static PatientDto from(Patient p) {
            return new PatientDto(p.getId(), p.getInitials(), p.getFullName(),
                    p.getAge(), p.getSex(), p.getCreatedBy(), p.getCreatedAt());
        }
    }
}
