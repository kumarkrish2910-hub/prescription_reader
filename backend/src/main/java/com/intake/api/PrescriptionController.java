package com.intake.api;

import com.intake.db.Patient;
import com.intake.db.PatientRepository;
import com.intake.db.Prescription;
import com.intake.db.PrescriptionRepository;
import com.intake.db.User;
import com.intake.pipeline.UploadExtractor;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import static org.springframework.http.HttpStatus.*;

@RestController
@RequestMapping("/api/prescriptions")
public class PrescriptionController {

    private static final Logger log = LoggerFactory.getLogger(PrescriptionController.class);

    private final PrescriptionRepository prescriptions;
    private final PatientRepository patients;
    private final CurrentUser currentUser;
    private final UploadExtractor uploadExtractor;
    private final Path documentsDir;
    private final Path fixturesDir;
    private final Path outDir;

    public PrescriptionController(
            PrescriptionRepository prescriptions,
            PatientRepository patients,
            CurrentUser currentUser,
            UploadExtractor uploadExtractor,
            @Value("${intake.documents.path}") String documentsDir,
            @Value("${intake.fixtures.path}") String fixturesDir,
            @Value("${intake.out.path}") String outDir) {
        this.prescriptions = prescriptions;
        this.patients = patients;
        this.currentUser = currentUser;
        this.uploadExtractor = uploadExtractor;
        this.documentsDir = Path.of(documentsDir);
        this.fixturesDir = Path.of(fixturesDir);
        this.outDir = Path.of(outDir);
    }

    @GetMapping
    public List<PrescriptionDto> list(HttpServletRequest req) {
        currentUser.require(req);
        return prescriptions.findAllByOrderByCreatedAtDesc().stream()
                .map(p -> PrescriptionDto.from(p, patients.findById(p.getPatientId()).orElse(null)))
                .toList();
    }

    @DeleteMapping("/{id}")
    public void delete(HttpServletRequest req, @PathVariable Long id) throws IOException {
        currentUser.requireRole(req, User.Role.COMPOUNDER);
        Prescription p = prescriptions.findById(id)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "prescription not found"));

        // Remove on-disk artifacts so the UI and filesystem stay in sync.
        Files.deleteIfExists(documentsDir.resolve(p.getDocumentId() + ".txt"));
        Files.deleteIfExists(fixturesDir.resolve(p.getDocumentId() + ".json"));
        Files.deleteIfExists(outDir.resolve(p.getDocumentId() + ".json"));

        prescriptions.delete(p);
        log.info("deleted prescription {} (doc {})", id, p.getDocumentId());
    }

    /** Doctor signs off on an extraction. Only works if status == EXTRACTED. */
    @PostMapping("/doc/{documentId}/mark-reviewed")
    public PrescriptionDto markReviewed(HttpServletRequest req, @PathVariable String documentId) {
        currentUser.requireRole(req, User.Role.DOCTOR);
        Prescription p = prescriptions.findByDocumentId(documentId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "prescription not found"));
        if (p.getStatus() != Prescription.Status.EXTRACTED) {
            throw new ResponseStatusException(BAD_REQUEST,
                    "only EXTRACTED prescriptions can be marked reviewed; current status is " + p.getStatus());
        }
        p.setStatus(Prescription.Status.REVIEWED);
        prescriptions.save(p);
        log.info("prescription {} ({}) marked REVIEWED", p.getId(), documentId);
        return PrescriptionDto.from(p, patients.findById(p.getPatientId()).orElse(null));
    }

    /** Lookup a prescription by its document id (so UI can link review screen → DB row). */
    @GetMapping("/doc/{documentId}")
    public PrescriptionDto byDocumentId(HttpServletRequest req, @PathVariable String documentId) {
        currentUser.require(req);
        Prescription p = prescriptions.findByDocumentId(documentId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "prescription not found"));
        return PrescriptionDto.from(p, patients.findById(p.getPatientId()).orElse(null));
    }

    @PostMapping("/upload")
    public PrescriptionDto upload(
            HttpServletRequest req,
            @RequestParam("patientId") Long patientId,
            @RequestParam("file") MultipartFile file) throws IOException {

        User me = currentUser.requireRole(req, User.Role.COMPOUNDER);
        Patient patient = patients.findById(patientId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "patient not found"));

        if (file.isEmpty()) {
            throw new ResponseStatusException(BAD_REQUEST, "file is empty");
        }
        String name = file.getOriginalFilename();
        if (name == null || !name.toLowerCase().endsWith(".txt")) {
            throw new ResponseStatusException(BAD_REQUEST, "only .txt files are supported right now");
        }

        // next document id
        String docId = nextUploadId();
        Files.createDirectories(documentsDir);
        Files.writeString(documentsDir.resolve(docId + ".txt"),
                new String(file.getBytes(), StandardCharsets.UTF_8));

        // seed a 'seed_pending' fixture + empty output so UI can show it
        seedEmptyFixture(docId);
        seedEmptyOutput(docId);

        Prescription saved = prescriptions.save(new Prescription(
                patient.getId(), docId, Prescription.Status.PENDING, me.getId()));

        log.info("compounder {} uploaded {} for patient {}", me.getUsername(), docId, patient.getInitials());

        // Fire the AI extraction in the background. Returns instantly.
        uploadExtractor.triggerAsync(docId);

        return PrescriptionDto.from(saved, patient);
    }

    private String nextUploadId() {
        long n = prescriptions.count() + 1;
        return "UPL-" + String.format("%06d", n);
    }

    private void seedEmptyFixture(String docId) throws IOException {
        Files.createDirectories(fixturesDir);
        String fixture = """
                {
                  "doc_id": "%s",
                  "model": "upload-placeholder",
                  "prompt_hash": "sha256:seed",
                  "response": "{\\"flags\\":[\\"seed_pending\\"],\\"cases\\":[]}",
                  "recorded_at": "%s"
                }
                """.formatted(docId, Instant.now().toString());
        Files.writeString(fixturesDir.resolve(docId + ".json"), fixture);
    }

    private void seedEmptyOutput(String docId) throws IOException {
        Files.createDirectories(outDir);
        String out = """
                {
                  "document_id": "%s",
                  "catalog_version": "1.0",
                  "model": "upload-placeholder",
                  "flags": ["seed_pending"],
                  "cases": []
                }
                """.formatted(docId);
        Files.writeString(outDir.resolve(docId + ".json"), out);
    }

    public record PrescriptionDto(
            Long id,
            Long patientId,
            String patientInitials,
            String documentId,
            String status,
            Long uploadedBy,
            Instant createdAt) {
        static PrescriptionDto from(Prescription p, Patient patient) {
            return new PrescriptionDto(
                    p.getId(), p.getPatientId(),
                    patient == null ? "?" : patient.getInitials(),
                    p.getDocumentId(), p.getStatus().name(),
                    p.getUploadedBy(), p.getCreatedAt());
        }
    }
}
