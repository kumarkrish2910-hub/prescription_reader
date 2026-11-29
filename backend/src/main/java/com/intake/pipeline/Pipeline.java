package com.intake.pipeline;

import com.intake.catalog.Catalog;
import com.intake.llm.LlmProvider;
import com.intake.llm.LlmResponse;
import com.intake.output.CaseOutput;
import com.intake.output.DocumentOutput;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/**
 * Main orchestrator. For each document:
 *   read → prompt → LLM (or replay) → parse → validate → write.
 */
@Service
public class Pipeline {

    private final Catalog catalog;
    private final PromptBuilder promptBuilder;
    private final LlmProvider llm;
    private final ResponseParser parser;
    private final CaseAssembler assembler;
    private final OutputWriter writer;

    private final Path documentsDir;
    private final Path outDir;

    public Pipeline(Catalog catalog,
                    PromptBuilder promptBuilder,
                    LlmProvider llm,
                    ResponseParser parser,
                    CaseAssembler assembler,
                    OutputWriter writer,
                    @Value("${intake.documents.path}") String documentsDir,
                    @Value("${intake.out.path}") String outDir) {
        this.catalog = catalog;
        this.promptBuilder = promptBuilder;
        this.llm = llm;
        this.parser = parser;
        this.assembler = assembler;
        this.writer = writer;
        this.documentsDir = Path.of(documentsDir);
        this.outDir = Path.of(outDir);
    }

    /** Process every Dxx.txt in documents/. Returns the list of doc ids processed. */
    public List<String> runAll() throws IOException {
        List<String> ids = new ArrayList<>();
        try (Stream<Path> files = Files.list(documentsDir)) {
            List<Path> txts = files
                    .filter(p -> p.getFileName().toString().matches("(D\\d+|UPL-\\d+)\\.txt"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
            for (Path p : txts) {
                String id = p.getFileName().toString().replace(".txt", "");
                runOne(id);
                ids.add(id);
            }
        }
        return ids;
    }

    public DocumentOutput runOne(String docId) throws IOException {
        Path docFile = documentsDir.resolve(docId + ".txt");
        if (!Files.exists(docFile)) {
            throw new IllegalArgumentException("document not found: " + docId);
        }
        String text = Files.readString(docFile);
        String prompt = promptBuilder.build(catalog, text);

        LlmResponse response = llm.ask(docId, prompt);

        ResponseParser.ParsedResponse parsed = parser.parse(response.text());
        CaseAssembler.Result assembled = assembler.assemble(catalog, parsed.cases(), text);

        List<String> flags = new ArrayList<>(parsed.flags());
        flags.addAll(assembled.flags());

        DocumentOutput out = new DocumentOutput(
                docId,
                catalog.catalogVersion(),
                response.model(),
                flags,
                assembled.cases()
        );
        writer.write(outDir, out);
        return out;
    }
}
