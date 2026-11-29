package com.intake.pipeline;

import com.intake.catalog.Catalog;
import com.intake.db.Prescription;
import com.intake.db.PrescriptionRepository;
import com.intake.llm.LlmConfig;
import com.intake.llm.LlmResponse;
import com.intake.output.DocumentOutput;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Runs the extraction pipeline for a single uploaded document on a background
 * thread so the upload HTTP call returns immediately. On completion, flips the
 * matching Prescription row from PENDING → EXTRACTED.
 *
 * Unlike the startup Pipeline (which uses the default LlmProvider — replay),
 * this service uses the live Gemini provider.
 */
@Service
public class UploadExtractor {

    private static final Logger log = LoggerFactory.getLogger(UploadExtractor.class);

    private final Catalog catalog;
    private final PromptBuilder promptBuilder;
    private final LlmConfig.LiveLlmProvider live;
    private final ResponseParser parser;
    private final CaseAssembler assembler;
    private final OutputWriter writer;
    private final PrescriptionRepository prescriptions;

    private final Path documentsDir;
    private final Path outDir;

    private final ExecutorService exec = Executors.newVirtualThreadPerTaskExecutor();

    public UploadExtractor(Catalog catalog,
                           PromptBuilder promptBuilder,
                           LlmConfig.LiveLlmProvider live,
                           ResponseParser parser,
                           CaseAssembler assembler,
                           OutputWriter writer,
                           PrescriptionRepository prescriptions,
                           @Value("${intake.documents.path}") String documentsDir,
                           @Value("${intake.out.path}") String outDir) {
        this.catalog = catalog;
        this.promptBuilder = promptBuilder;
        this.live = live;
        this.parser = parser;
        this.assembler = assembler;
        this.writer = writer;
        this.prescriptions = prescriptions;
        this.documentsDir = Path.of(documentsDir);
        this.outDir = Path.of(outDir);
    }

    /** Non-blocking. The caller returns immediately; extraction happens in the background. */
    public void triggerAsync(String docId) {
        exec.submit(() -> {
            try {
                runOne(docId);
            } catch (Exception e) {
                log.error("async extraction failed for {}", docId, e);
                String cause = rootCauseMessage(e);
                markFailed(docId, cause);
            }
        });
    }

    private String rootCauseMessage(Throwable t) {
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        return (root.getMessage() == null ? root.getClass().getSimpleName() : root.getMessage());
    }

    private void runOne(String docId) throws IOException {
        Path docFile = documentsDir.resolve(docId + ".txt");
        if (!Files.exists(docFile)) {
            throw new IllegalArgumentException("document not found: " + docId);
        }
        String text = Files.readString(docFile);
        String prompt = promptBuilder.build(catalog, text);

        log.info("live extraction start for {}", docId);
        LlmResponse response = live.require().ask(docId, prompt);

        ResponseParser.ParsedResponse parsed = parser.parse(response.text());
        CaseAssembler.Result assembled = assembler.assemble(catalog, parsed.cases(), text);

        List<String> flags = new java.util.ArrayList<>(parsed.flags());
        flags.addAll(assembled.flags());

        DocumentOutput out = new DocumentOutput(
                docId,
                catalog.catalogVersion(),
                response.model(),
                flags,
                assembled.cases());

        writer.write(outDir, out);
        markExtracted(docId);
        log.info("live extraction done for {} — {} cases, flags={}", docId, out.cases().size(), out.flags());
    }

    private void markExtracted(String docId) {
        prescriptions.findByDocumentId(docId).ifPresent(p -> {
            p.setStatus(Prescription.Status.EXTRACTED);
            prescriptions.save(p);
        });
    }

    private void markFailed(String docId, String reason) {
        try {
            // Write an output with a failure flag so the UI shows something sensible.
            DocumentOutput failure = new DocumentOutput(
                    docId, catalog.catalogVersion(), "extraction-failed",
                    List.of("extraction_failed: " + reason),
                    List.of());
            writer.write(outDir, failure);
        } catch (Exception ignore) {
            // best-effort — if even this fails, logs already captured the real error
        }
    }
}
