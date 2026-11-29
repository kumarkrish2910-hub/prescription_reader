package com.intake.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/documents")
public class DocumentsController {

    private final Path documentsDir;
    private final Path outDir;
    private final ObjectMapper mapper = new ObjectMapper()
            .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);

    public DocumentsController(@Value("${intake.documents.path}") String documentsDir,
                               @Value("${intake.out.path}") String outDir) {
        this.documentsDir = Path.of(documentsDir);
        this.outDir = Path.of(outDir);
    }

    @GetMapping
    public List<Summary> list() throws IOException {
        List<Summary> summaries = new ArrayList<>();
        try (Stream<Path> files = Files.list(documentsDir)) {
            List<Path> txts = files
                    .filter(p -> p.getFileName().toString().matches("(D\\d+|UPL-\\d+)\\.txt"))
                    .sorted(Comparator.comparing(p -> p.getFileName().toString()))
                    .toList();
            for (Path p : txts) {
                summaries.add(buildSummary(p));
            }
        }
        return summaries;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Detail> detail(@PathVariable String id) throws IOException {
        Path docFile = documentsDir.resolve(id + ".txt");
        Path outFile = outDir.resolve(id + ".json");
        if (!Files.exists(docFile)) {
            return ResponseEntity.notFound().build();
        }
        String text = Files.readString(docFile);
        String title = firstLine(text);
        JsonNode extraction = Files.exists(outFile)
                ? mapper.readTree(outFile.toFile())
                : null;
        return ResponseEntity.ok(new Detail(id, title, text, extraction));
    }

    private Summary buildSummary(Path doc) throws IOException {
        String id = doc.getFileName().toString().replace(".txt", "");
        String title = firstLine(Files.readString(doc));

        Path outFile = outDir.resolve(id + ".json");
        int caseCount = 0;
        List<String> flags = List.of();
        if (Files.exists(outFile)) {
            JsonNode node = mapper.readTree(outFile.toFile());
            caseCount = node.path("cases").size();
            flags = new ArrayList<>();
            for (JsonNode f : node.path("flags")) flags.add(f.asText());
        }
        return new Summary(id, title, caseCount, flags);
    }

    private String firstLine(String text) {
        for (String line : text.split("\\R")) {
            String t = line.trim();
            if (!t.isEmpty()) return t;
        }
        return "(empty document)";
    }

    public record Summary(String id, String title, int caseCount, List<String> flags) {}
    public record Detail(String id, String title, String text, JsonNode extraction) {}
}
