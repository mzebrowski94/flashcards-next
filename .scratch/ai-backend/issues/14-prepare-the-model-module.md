Type: task
Status: resolved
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

## Answer

Every guarded edit and dependency is in; nothing uses LangChain4j yet.

- Root `pom.xml`: `<module>model</module>` between `core` and `viewmodel`; `model` in `dependencyManagement`; `dev.langchain4j:langchain4j-bom` imported, property `langchain4j.version` = 1.25.0; `org.slf4j:slf4j-nop` and `org.slf4j:slf4j-api`, property `slf4j.version` = 2.0.20, the `slf4j-api` that `langchain4j-core` 1.25.0 brings.
- Convergence pin: `slf4j-api` 2.0.20 in `dependencyManagement`. With `model` on its test classpath, `architecture` saw 2.0.19 from ArchUnit 1.5.1 beside LangChain4j's 2.0.20.
- `model/pom.xml`: `core`, `core` test-jar (test), `langchain4j-open-ai`, `langchain4j-anthropic`. They bring `langchain4j-core`, `-http-client` and `-http-client-jdk` 1.25.0, `langchain4j-reactive-streaming` 1.25.0-beta35, Jackson 2.23.0 (`jackson-annotations` 2.23), jtokkit 1.1.0 and mutiny-zero 1.3.1. The module holds only `dev/projectf/model/package-info.java` (`@NullMarked`).
- `ui/pom.xml`: `model`, `slf4j-nop` at `runtime`. `architecture/pom.xml`: `model` at `test`.
- `CLAUDE.md` Modules: "`model`: the `Model` port's implementations over LangChain4j; only `ui` reaches it."
- `config/checkstyle.xml`: `SuppressWarnings` `format` is `^(?!Interruption$).*$`; a `SuppressionSingleFilter` lifts `IllegalCatch` for `model/src/main/java/dev/projectf/model/ProviderModel.java` only. A throwaway probe confirmed it: `ProviderModel` with `@SuppressWarnings("Interruption")` and `catch (RuntimeException e)` passed, and the same code in another file failed both checks.

`verify.sh` passes, with Enforcer's dependency convergence green in every module. `install` followed by `exec:exec@run` starts the app with no error in its output.
