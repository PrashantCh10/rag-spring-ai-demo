# RAG explained visually, and built in Java

[![build](https://github.com/PrashantCh10/rag-spring-ai-demo/actions/workflows/build.yml/badge.svg)](https://github.com/PrashantCh10/rag-spring-ai-demo/actions/workflows/build.yml)
![Java 21+](https://img.shields.io/badge/Java-21%2B-blue) ![Spring AI 2.1](https://img.shields.io/badge/Spring%20AI-2.1-brightgreen) ![License](https://img.shields.io/badge/license-Apache--2.0-lightgrey)

▶ **Watch the video:** *RAG Explained Visually (and Built in Java)* on the **Brew & Bit** YouTube channel (link coming at launch).

The demo app from the video: a support assistant for **Steamline Coffee Co.** (a fictional company) that answers
customer questions from its refund policy, using **RAG** (Retrieval-Augmented Generation).

Everything runs on your own laptop, for free. Your documents never leave your machine.

## What you need
- **Java 21** or newer
- **Docker** (Docker Desktop on Windows/macOS, or Docker Engine on Linux)
- About **8 GB of free RAM** and **6 GB of disk** for the two AI models

You don't need Maven: the project includes the Maven wrapper (`./mvnw`).

## Run it
```bash
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
```
Spring Boot starts **PostgreSQL + pgvector** and **Ollama** for you from `compose.yaml`.
The first start downloads two models (about 5 GB), so it can take a few minutes. Later starts are fast.

## Ask questions
```bash
# Without RAG - the model answers from memory
curl -G "http://localhost:8080/ask-plain" --data-urlencode "question=Can I return a bag of coffee that I already opened?"

# With RAG - the answer comes from the policy, with sources
curl -G "http://localhost:8080/ask" --data-urlencode "question=Can I return a bag of coffee that I already opened?"
```
Try your own questions, for example *"Money got debited twice on UPI. What should I do?"*

Check everything at once with `./smoke-test.sh` (while the app is running).

## How it works
| Step | Where |
|---|---|
| Read the policy, one chunk per section, embed and store it (once) | `PolicyIngestor.java` |
| Find the closest chunks and add them to the prompt | `QuestionAnswerAdvisor` in `SupportController.java` |
| See the exact prompt the model receives | `SimpleLoggerAdvisor` → the app's log |
| Say "I don't know" when nothing in the policy matches | the `if` at the start of `ask()` |

## Versions (tested 23 Nov 2026)
| Component | Version |
|---|---|
| Spring Boot | 4.2.0 |
| Spring AI | 2.1.0 |
| PostgreSQL + pgvector | `pgvector/pgvector:pg17` |
| Ollama | 0.40.17 |
| Chat model | `qwen2.5:7b` (Apache-2.0) |
| Embedding model | `nomic-embed-text` (768 dimensions) |

**Why `qwen2.5:7b`?** We tested five small local models on the questions from the video. It answered every policy
question correctly and its license (Apache-2.0) allows any use. The 3B version has a research-only license.

## Notes
- The database password in `compose.yaml` is for this local demo only. Never reuse it.
- Spring AI 2.x renamed the model properties: use `spring.ai.ollama.chat.model` and `spring.ai.ollama.embedding.model`
  (the older `...chat.options.model` still works but is deprecated).
- Spring AI 2.1 can also download an optional "decision" model. This demo doesn't use it, so it is switched off
  (`spring.ai.ollama.init.decision.include=false`), which saves an ~850 MB download.

## Found a problem?
Open an [issue](https://github.com/PrashantCh10/rag-spring-ai-demo/issues). For security problems, see [SECURITY.md](SECURITY.md).

## License
[Apache-2.0](LICENSE). The refund policy and "Steamline Coffee Co." are fictional.
