Type: grilling
Status: ready-for-human
Blocked by: 01, 02

# Library and adapter shape

## Question

Which library does the `model` module use, and how many adapters are there: one per Provider, or Ollama served by the OpenAI-compatible adapter with Ollama's own defaults and Model list? Decide from the findings of [AI library for Java](01-ai-library-for-java.md) and [Provider APIs](02-provider-apis.md). The dependency enters through this HITL ticket. Questions the research left for the human: the size budget for the packaged app, owning two wire formats against LangChain4j's release pace, and Jackson 2 or 3 if no library is chosen. An ADR: the library is hard to reverse.
