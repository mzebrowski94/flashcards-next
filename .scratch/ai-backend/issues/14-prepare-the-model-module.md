Type: task
Status: ready-for-human
Blocked by:

# Prepare the model module

## Question

Every edit the build of the real Model backend needs on a guarded path, and every new dependency, so no AFK ticket after it waits on a permission. The human does it with an agent, online (as [Add Ikonli and commonmark-java dependencies](../../ui-skeleton/issues/01-add-ui-dependencies.md) was done). The decisions are in [Model module and its fence](04-model-module-and-fence.md), [Library and adapter shape](05-library-and-adapter-shape.md), [Failures, timeouts and cancel](08-failures-timeouts-and-cancel.md) and [Implementation tickets](13-implementation-tickets.md).

- Root `pom.xml`: `<module>model</module>` (after `core`, before `viewmodel`); `model` in `dependencyManagement`; `dev.langchain4j:langchain4j-bom` 1.25.0 imported there; the `org.slf4j:slf4j-nop` version pinned to the `slf4j-api` LangChain4j brings.
- `model/pom.xml` (artifactId `model`): `core` (and its test-jar for tests), `langchain4j-open-ai`, `langchain4j-anthropic`; nothing else. The module holds only `dev/projectf/model/package-info.java` (`@NullMarked`, like the other packages).
- `ui/pom.xml`: `model`, and `slf4j-nop` at `runtime` scope. `architecture/pom.xml`: `model` at `test` scope.
- `CLAUDE.md` "Modules": a `model` line, e.g. "`model`: the `Model` port's implementations over LangChain4j; only `ui` reaches it."
- `config/checkstyle.xml`: the `SuppressWarnings` module's `format` exempts `Interruption` (for `Future.cancel(true)` in `AiPanelViewModel`), and `IllegalCatch` is suppressed for `model/src/main/java/dev/projectf/model/ProviderModel.java` only (the class that alone catches `RuntimeException` from LangChain4j, [ADR 0002](../../../docs/adr/0002-langchain4j-for-the-model-backend.md)).

## Done when

- `.claude/scripts/verify.sh` passes, Enforcer and the convergence and version rules included.
- `./mvnw -q install -DskipTests && ./mvnw -q -pl ui exec:exec@run` still starts the app.
- The answer records the versions added and any convergence pin it needed.
