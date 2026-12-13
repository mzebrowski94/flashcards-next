Type: research
Status: resolved

# OS credential store from Java

## Question

Which Java library, if any, stores an API key in the OS credential store (Windows Credential Manager, macOS Keychain, Linux Secret Service / libsecret) for a desktop app on JDK 25, classpath, no JPMS module?

For each candidate (java-keyring, Microsoft's credential-secure-storage-for-java, a JNA- or FFM-based approach of our own, others found): platforms covered, how it reaches the OS (JNA, FFM, a shelled-out command), transitive dependencies and size, licence, maintenance, behaviour when no store is available (a headless Linux without Secret Service), and how a test can fake it. Also: what common practice is for the environment variable fallback names (`ANTHROPIC_API_KEY`, `OPENAI_API_KEY`).

## Answer

Findings on the local branch `research/os-credential-store` (commit `d212e38`), file `.scratch/ai-backend/research/os-credential-store.md`; read it with `git show research/os-credential-store:.scratch/ai-backend/research/os-credential-store.md`.

The two known libraries are unmaintained (Microsoft's `credential-secure-storage-for-java` archived 2025-03-07; `java-keyring` 1.0.4 from 2023, pinning JNA 5.13.0), and every maintained alternative is months old with one maintainer (`photos.sluice:secret-store` 1.0.1 has no runtime dependencies). Recommendation, input to [Where the key lives](07-where-the-key-lives.md): our own small FFM adapter behind a port, Windows Credential Manager first (four `advapi32` functions), the environment variable as the fallback; `secret-store` as the alternative. Any native route needs `--enable-native-access=ALL-UNNAMED` in the run profile, the surefire `argLine` and the packaged launcher. The store guards against other accounts and copied files, not against other programs of the same user. Fallback names: `ANTHROPIC_API_KEY`, `OPENAI_API_KEY` (and `OPENAI_BASE_URL`); Ollama needs none; a set variable usually wins over a stored key. Tests fake our port, never a library. Open for the human: which operating systems must store a key in the first release, and whether a young single-maintainer dependency is acceptable for this code.
