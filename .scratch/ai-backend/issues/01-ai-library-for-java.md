Type: research
Status: resolved

# AI library for Java

## Question

Which library should the `model` module use to call Ollama, Anthropic and OpenAI-compatible servers? Compare, with current versions as of December 2026:

- **Spring AI**, used without Spring Boot: can its chat clients be built by hand, and what does that pull in (spring-core, spring-context, spring-web/webflux, Reactor, Jackson, Micrometer)?
- **LangChain4j**: its Ollama, Anthropic and OpenAI modules, which HTTP client they use, what they pull in.
- **The official SDKs**: the Anthropic Java SDK and the OpenAI Java SDK (also usable for Ollama's OpenAI-compatible endpoint), and whether Ollama has a maintained Java client.
- **No library**: `java.net.http.HttpClient` with a JSON library (Jackson or a smaller one), against three small APIs.

Criteria, each answered per option:

- Works with no Spring container; built by hand in a composition root.
- Dependency weight (transitive jar count and size) and how likely it is to converge with the Maven Enforcer's dependency convergence rule.
- JDK 25, classpath (no JPMS module); no annotation processors forced on our code.
- Cancel: does interrupting the calling virtual thread stop the HTTP request? Does a blocking call exist, or only async or reactive?
- Timeouts per call.
- Structured output (a JSON reply bound to a record), for a later `VoiceEvaluation`.
- Streaming, for later.
- Listing a Provider's Models.
- Release cadence, API stability, licence.

The project uses only single-shot prompts per AI action and a Follow-up chat history: no tools, no RAG, no agents.

## Answer

Findings on the local branch `research/ai-library-for-java` (commit `28efb84`), file `.scratch/ai-backend/research/ai-library-for-java.md`; read it with `git show research/ai-library-for-java:.scratch/ai-backend/research/ai-library-for-java.md`.

Recommendation, input to [Library and adapter shape](05-library-and-adapter-shape.md): no AI library. `java.net.http.HttpClient` with Jackson databind 2.x, an Anthropic adapter and an OpenAI Chat Completions adapter that also serves Ollama. Runner-up LangChain4j 1.25.0 (14 jars, 7.3 MB, converges, but timeouts only per model instance and an interrupt arrives wrapped in a `RuntimeException`). Spring AI 2.1.0 (61 jars, about 142 MB, 17 convergence conflicts, now a layer over the official SDKs) and the official SDKs (about 123 MB, 10 conflicts, undeclared checked `InterruptedException` from Kotlin, a breaking OpenAI 5.0.0 on 2026-12-06) are not recommended. Interrupting a virtual thread stopped the JDK client in 3 ms with a checked `InterruptedException`, tested over plain HTTP only. Open for the human: the package size budget, owning the wire formats against LangChain4j's release pace, Jackson 2 or 3.
