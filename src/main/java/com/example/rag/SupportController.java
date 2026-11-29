package com.example.rag;

import java.util.List;
import java.util.Objects;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Phase 2 - answering. Two endpoints to compare:
 *  /ask-plain : the model answers from memory (closed-book exam)
 *  /ask       : RAG - the advisor finds the right chunks first (open-book exam)
 */
@RestController
class SupportController {

    record Answer(String answer, List<String> sources) {}

    private static final String DONT_KNOW = "I don't know. Please email support@steamline.example.";

    private final ChatClient plainClient;
    private final ChatClient ragClient;
    private final VectorStore vectorStore;
    private final SearchRequest search = SearchRequest.builder()
            .topK(4)                  // up to 4 chunks
            .similarityThreshold(0.5) // ignore weak matches
            .build();

    SupportController(ChatClient.Builder builder, VectorStore vectorStore) {
        this.vectorStore = vectorStore;
        this.plainClient = builder.clone().build();
        this.ragClient = builder.clone()
                .defaultSystem("""
                        You are the support assistant of Steamline Coffee Co.
                        Answer in two or three short sentences.
                        Never talk about yourself or about other companies.
                        """)
                .defaultAdvisors(
                        QuestionAnswerAdvisor.builder(vectorStore).searchRequest(search).build(),
                        new SimpleLoggerAdvisor()) // logs the full prompt the model receives
                .build();
    }

    @GetMapping("/ask-plain")
    String askPlain(@RequestParam String question) {
        return plainClient.prompt().user(question).call().content();
    }

    @GetMapping("/ask")
    Answer ask(@RequestParam String question) {
        // Gotcha #4 from the video: if no part of the policy matches, don't let the model guess
        if (vectorStore.similaritySearch(SearchRequest.from(search).query(question).build()).isEmpty()) {
            return new Answer(DONT_KNOW, List.of());
        }

        var response = ragClient.prompt().user(question).call().chatClientResponse();
        String answer = Objects.requireNonNull(response.chatResponse()).getResult().getOutput().getText();

        @SuppressWarnings("unchecked")
        var retrieved = (List<Document>) response.context().getOrDefault(QuestionAnswerAdvisor.RETRIEVED_DOCUMENTS, List.of());
        var sources = retrieved.stream()
                .map(doc -> String.valueOf(doc.getMetadata().getOrDefault("title", "refund-policy.md")))
                .distinct()
                .toList();

        return new Answer(answer, sources);
    }
}
