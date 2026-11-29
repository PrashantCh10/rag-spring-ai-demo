package com.example.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.reader.markdown.MarkdownDocumentReader;
import org.springframework.ai.reader.markdown.config.MarkdownDocumentReaderConfig;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

/**
 * Phase 1 - indexing. Runs once when the app starts:
 * read the policy section by section, split long sections, embed and store them.
 */
@Component
class PolicyIngestor implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PolicyIngestor.class);

    private final VectorStore vectorStore;
    private final Resource policy;

    PolicyIngestor(VectorStore vectorStore, @Value("classpath:docs/refund-policy.md") Resource policy) {
        this.vectorStore = vectorStore;
        this.policy = policy;
    }

    @Override
    public void run(ApplicationArguments args) {
        // Gotcha #3 from the video: don't add the same documents again on every restart
        var existing = vectorStore.similaritySearch(SearchRequest.builder().query("refund").topK(1).build());
        if (existing != null && !existing.isEmpty()) {
            log.info("Policy already indexed - skipping");
            return;
        }

        var sections = new MarkdownDocumentReader(policy, MarkdownDocumentReaderConfig.defaultConfig()).get(); // one document per heading
        var chunks = new TokenTextSplitter().apply(sections); // splits any section that is too long
        vectorStore.add(chunks); // calls the embedding model for every chunk, then stores text + numbers

        log.info("Indexed the refund policy as {} chunks", chunks.size());
    }
}
