package com.intake.api;

import com.intake.pipeline.Pipeline;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

/**
 * On boot, process every document once so out/ is populated for the UI.
 * Idempotent — overwrites the same out/*.json files.
 *
 * When intake.pipeline.exit-after=true (set by replay.sh), the app shuts down
 * after processing so the script finishes. In normal API mode it just runs
 * once and Spring keeps serving.
 */
@Component
public class StartupPipelineRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupPipelineRunner.class);
    private final Pipeline pipeline;
    private final ApplicationContext context;
    private final boolean exitAfter;

    public StartupPipelineRunner(Pipeline pipeline,
                                 ApplicationContext context,
                                 @Value("${intake.pipeline.exit-after:false}") boolean exitAfter) {
        this.pipeline = pipeline;
        this.context = context;
        this.exitAfter = exitAfter;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        var ids = pipeline.runAll();
        log.info("Startup pipeline processed {} documents: {}", ids.size(), ids);

        if (exitAfter) {
            log.info("exit-after=true — shutting down");
            System.exit(org.springframework.boot.SpringApplication.exit(context));
        }
    }
}
