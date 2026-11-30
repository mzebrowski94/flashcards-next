Type: task
Status: ready-for-human

# Add Ikonli and commonmark-java dependencies

## Question

The build needs an icon library and a Markdown parser before any screen is built, and both touch the guarded root `pom.xml`, so the human does this with an agent, online.

Add, with versions as properties in the root `pom.xml` `dependencyManagement` and the dependencies themselves in `ui/pom.xml`:

- `org.kordamp.ikonli:ikonli-javafx` and `org.kordamp.ikonli:ikonli-material2-pack` (icons; Material Design 2, outlined variants preferred).
- `org.commonmark:commonmark` (Markdown in card answers; rendering lives in `ui`).

## Done when

- `.claude/scripts/verify.sh` passes, including Enforcer and the `/upgrade-deps` version rules.
- `./mvnw -q install -DskipTests && ./mvnw -q -pl ui exec:exec@run` still starts the app.
- The answer records the versions added.
