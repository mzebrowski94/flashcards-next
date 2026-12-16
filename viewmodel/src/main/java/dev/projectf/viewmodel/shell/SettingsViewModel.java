package dev.projectf.viewmodel.shell;

import dev.projectf.core.config.ConfigException;
import dev.projectf.core.model.CredentialStore;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelCatalog;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import dev.projectf.viewmodel.UiThread;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javafx.beans.Observable;
import javafx.beans.binding.Bindings;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableObjectValue;
import javafx.beans.value.ObservableStringValue;
import org.jspecify.annotations.Nullable;

public final class SettingsViewModel {

  private static final String LEAVE_KEY = "Esc";
  private static final String SAVE_KEY = "Ctrl+S";
  private static final String TEST_KEY = "Ctrl+T";
  private static final String TIMEOUT_KEY = "model.timeout";
  private static final String API_KEY = "apiKey";
  private static final int SHOWN_KEY_CHARACTERS = 4;
  private static final String OPENAI_COMPATIBLE_EXAMPLE = "http://localhost:1234/v1";
  private static final ModelConfig NO_CONNECTION =
      new ModelConfig(ModelConfig.Provider.NONE, "", "", Duration.ZERO);
  private static final Pattern WHOLE_SECONDS = Pattern.compile("\\d{1,9}");

  private final ShellViewModel shell;
  private final HomeViewModel home;
  private final AiPanelViewModel ai;
  private final ConfigStore store;
  private final CredentialStore keys;
  private final Function<String, @Nullable String> environment;
  private final Function<ModelConfig, Model> models;
  private final BiFunction<ModelConfig, @Nullable String, ModelCatalog> catalogs;
  private final UiThread uiThread;
  private final Executor background;
  private final ObjectProperty<ModelConfig> saved;
  private final ObjectProperty<ModelConfig.Provider> provider =
      new SimpleObjectProperty<>(ModelConfig.Provider.NONE);
  private final StringProperty address = new SimpleStringProperty("");
  private final StringProperty name = new SimpleStringProperty("");
  private final StringProperty timeout = new SimpleStringProperty("");
  private final StringProperty key = new SimpleStringProperty("");
  private final BooleanProperty replacing = new SimpleBooleanProperty();
  private final ObjectProperty<Map<ModelConfig.Provider, String>> storedEnds =
      new SimpleObjectProperty<>(Map.of());
  private final ObjectProperty<List<String>> refused = new SimpleObjectProperty<>(List.of());
  private final ObjectProperty<@Nullable Result> result = new SimpleObjectProperty<>();
  private final ObjectProperty<@Nullable Unread> unread = new SimpleObjectProperty<>();
  private final BooleanProperty leaving = new SimpleBooleanProperty();
  private final ObjectProperty<Listing> listing = new SimpleObjectProperty<>(Listing.NOTHING);
  private final ObjectProperty<@Nullable Listing> test = new SimpleObjectProperty<>();
  private int listRequests;
  private int testRequests;

  public SettingsViewModel(
      ShellViewModel shell,
      HomeViewModel home,
      AiPanelViewModel ai,
      ConfigStore store,
      CredentialStore keys,
      Function<String, @Nullable String> environment,
      Function<ModelConfig, Model> models,
      BiFunction<ModelConfig, @Nullable String, ModelCatalog> catalogs,
      UiThread uiThread,
      Executor background,
      ModelConfig saved) {
    this.shell = shell;
    this.home = home;
    this.ai = ai;
    this.store = store;
    this.keys = keys;
    this.environment = environment;
    this.models = models;
    this.catalogs = catalogs;
    this.uiThread = uiThread;
    this.background = background;
    this.saved = new SimpleObjectProperty<>(saved);
    shell.declareBack(Screen.SETTINGS, this::leave);
    shell
        .screenProperty()
        .subscribe((left, shown) -> {
          if (shown == Screen.SETTINGS && left != Screen.SETTINGS) {
            reset();
            reloadModels();
          }
        });
    reset();
  }

  public List<Shortcut> shortcuts() {
    return List.of(
        new Shortcut(List.of(LEAVE_KEY), "settings.leave", this::leave),
        new Shortcut(List.of(SAVE_KEY), "settings.save", this::save),
        new Shortcut(List.of(TEST_KEY), "settings.test", this::testConnection));
  }

  public void warnUnreadFile(Path path, String problem) {
    unread.set(new Unread(path, problem));
  }

  public List<ProviderRow> rows() {
    return Stream.of(
            ModelConfig.Provider.NONE,
            ModelConfig.Provider.OLLAMA,
            ModelConfig.Provider.ANTHROPIC,
            ModelConfig.Provider.OPENAI_COMPATIBLE)
        .map(shown ->
            new ProviderRow(
                key(shown),
                string(() -> providerName(shown)),
                captions(shown),
                Bindings.createBooleanBinding(() -> saved.get().provider() == shown, saved),
                provider.isEqualTo(shown),
                () -> choose(shown)))
        .toList();
  }

  public void choose(ModelConfig.Provider chosen) {
    if (chosen == provider.get()) {
      return;
    }
    provider.set(chosen);
    address.set("");
    name.set("");
    key.set("");
    replacing.set(false);
    refused.set(List.of());
    test.set(null);
    reloadModels();
  }

  public void reloadModels() {
    int request = ++listRequests;
    ModelConfig config = edited();
    Optional<Listing> missing = missing(config);
    if (missing.isPresent()) {
      listing.set(missing.get());
      return;
    }
    listing.set(Listing.LOADING);
    ModelCatalog catalog = catalogs.apply(config, typedKey().orElse(null));
    ask(
        catalog,
        names -> {
          if (listRequests == request) {
            listing.set(new Listing(Stage.LISTED, names, null, config));
          }
        },
        failure -> {
          if (listRequests == request) {
            listing.set(new Listing(Stage.FAILED, List.of(), failure, config));
          }
        });
  }

  public void addressEntered() {
    reloadModels();
  }

  public void keyLeft() {
    if (typedKey().isPresent()) {
      reloadModels();
    }
  }

  public void testConnection() {
    if (provider.get() == ModelConfig.Provider.NONE) {
      return;
    }
    int request = ++testRequests;
    ModelConfig config = edited();
    Optional<Listing> missing = missing(config);
    if (missing.isPresent()) {
      test.set(missing.get());
      return;
    }
    test.set(Listing.LOADING);
    ask(
        catalogs.apply(config, typedKey().orElse(null)),
        names -> {
          if (testRequests == request) {
            test.set(new Listing(Stage.LISTED, names, null, config));
          }
        },
        failure -> {
          if (testRequests == request) {
            test.set(new Listing(Stage.FAILED, List.of(), failure, config));
          }
        });
  }

  public void replaceKey() {
    replacing.set(true);
  }

  public void keepStoredKey() {
    replacing.set(false);
    key.set("");
  }

  public void deleteKey() {
    ModelConfig.Provider owner = provider.get();
    try {
      keys.delete(owner);
    } catch (IOException e) {
      result.set(new Result(false, () -> shell.format("settings.key.deleteFailed", message(e))));
    }
    storedEnds.set(readStoredEnds());
    replacing.set(false);
  }

  public void save() {
    leaving.set(false);
    Duration seconds = seconds(timeout.get());
    ModelConfig config = edited();
    List<String> refusedNow = new ArrayList<>(config.refusedKeys());
    if (seconds == null) {
      refusedNow.add(TIMEOUT_KEY);
    }
    String typed = key.get().strip();
    boolean storing = takesKey(config.provider()) && keys.available() && !typed.isEmpty();
    if (config.provider() == ModelConfig.Provider.ANTHROPIC
        && !storing
        && keyState(config.provider()) == KeyState.NONE) {
      refusedNow.add(API_KEY);
    }
    refused.set(List.copyOf(refusedNow));
    if (!refusedNow.isEmpty()) {
      result.set(new Result(false, () -> shell.format("settings.refused")));
      return;
    }
    try {
      store.save(config);
    } catch (ConfigException e) {
      result.set(
          new Result(
              false,
              () ->
                  shell.format(
                      "settings.writeFailed",
                      Objects.requireNonNullElse(e.getMessage(), e.toString()))));
      return;
    }
    if (storing) {
      try {
        keys.save(config.provider(), typed);
      } catch (IOException e) {
        result.set(new Result(false, () -> shell.format("settings.key.writeFailed", message(e))));
        return;
      }
    }
    saved.set(config);
    unread.set(null);
    home.dismissModelConfigWarning();
    ai.useSessionModel(models.apply(config));
    fill(config);
    result.set(new Result(true, () -> savedText(config)));
  }

  public void leave() {
    if (leaving.get()) {
      keepEditing();
    } else if (changed()) {
      leaving.set(true);
    } else {
      shell.previous();
    }
  }

  public void keepEditing() {
    leaving.set(false);
  }

  public void discard() {
    reset();
    shell.previous();
  }

  public StringProperty addressProperty() {
    return address;
  }

  public StringProperty nameProperty() {
    return name;
  }

  public StringProperty timeoutProperty() {
    return timeout;
  }

  public ObservableStringValue heading() {
    return shell.text("settings.heading");
  }

  public ObservableStringValue intro() {
    return shell.text("settings.intro");
  }

  public ObservableBooleanValue activeOff() {
    return Bindings.createBooleanBinding(
        () -> saved.get().provider() == ModelConfig.Provider.NONE, saved);
  }

  public ObservableStringValue activeText() {
    return string(
        () -> {
          ModelConfig active = saved.get();
          return active.provider() == ModelConfig.Provider.NONE
              ? shell.format("settings.active.off")
              : shell.format("settings.active", providerName(active.provider()), active.name());
        },
        saved);
  }

  public ObservableStringValue providersCaption() {
    return shell.text("settings.providers");
  }

  public ObservableStringValue detailKey() {
    return string(() -> key(provider.get()), provider);
  }

  public ObservableStringValue detailName() {
    return string(() -> providerName(provider.get()), provider);
  }

  public ObservableStringValue detailDescription() {
    return string(() -> shell.format(descriptionKey(provider.get())), provider);
  }

  public ObservableBooleanValue offShown() {
    return provider.isEqualTo(ModelConfig.Provider.NONE);
  }

  public ObservableStringValue offText() {
    return shell.text("settings.none.text");
  }

  public ObservableStringValue addressLabel() {
    return shell.text("settings.address");
  }

  public ObservableStringValue addressPrompt() {
    return string(
        () ->
            provider.get() == ModelConfig.Provider.OPENAI_COMPATIBLE
                ? OPENAI_COMPATIBLE_EXAMPLE
                : provider.get().defaultEndpoint(),
        provider);
  }

  public ObservableStringValue addressCaption() {
    return string(
        () ->
            provider.get() == ModelConfig.Provider.OPENAI_COMPATIBLE
                ? shell.format("settings.address.server")
                : shell.format("settings.address.default", providerName(provider.get())),
        provider);
  }

  public ObservableStringValue addressRefusal() {
    return refusal(ModelConfig.ENDPOINT_KEY, "settings.address.refused");
  }

  public ObservableStringValue nameLabel() {
    return shell.text("settings.name");
  }

  public ObservableStringValue namePrompt() {
    return shell.text("settings.name.prompt");
  }

  public ObservableObjectValue<List<String>> modelNames() {
    return Bindings.createObjectBinding(() -> listing.get().names(), listing);
  }

  public ObservableBooleanValue modelsLoading() {
    return Bindings.createBooleanBinding(() -> listing.get().stage() == Stage.LOADING, listing);
  }

  public ObservableBooleanValue modelsFailed() {
    return Bindings.createBooleanBinding(() -> listing.get().stage() == Stage.FAILED, listing);
  }

  public ObservableStringValue modelsCaption() {
    return string(
        () -> {
          Listing shown = listing.get();
          return switch (shown.stage()) {
            case NOTHING -> "";
            case LOADING -> shell.format("settings.models.loading");
            case LISTED ->
                shell.count(
                    "settings.models.count",
                    shown.names().size(),
                    providerName(shown.connection().provider()));
            case FAILED ->
                shell.cause(Objects.requireNonNull(shown.failure()))
                    + " "
                    + shell.format("settings.models.byHand");
            case NEEDS_KEY -> shell.format("settings.models.needKey");
            case NEEDS_ADDRESS -> shell.format("settings.models.needAddress");
          };
        },
        listing);
  }

  public ObservableStringValue reloadModelsText() {
    return shell.text("settings.models.reload");
  }

  public ObservableStringValue nameRefusal() {
    return refusal(ModelConfig.NAME_KEY, "settings.name.refused");
  }

  public ObservableStringValue timeoutLabel() {
    return shell.text("settings.timeout");
  }

  public ObservableStringValue timeoutUnit() {
    return shell.text("settings.timeout.unit");
  }

  public ObservableStringValue timeoutCaption() {
    return shell.text("settings.timeout.caption");
  }

  public ObservableStringValue timeoutRefusal() {
    return refusal(TIMEOUT_KEY, "settings.timeout.refused");
  }

  public ObservableBooleanValue keyShown() {
    return Bindings.createBooleanBinding(() -> takesKey(provider.get()), provider);
  }

  public ObservableStringValue keyLabel() {
    return shell.text("settings.key");
  }

  public ObservableBooleanValue storedKeyShown() {
    return Bindings.createBooleanBinding(
        () -> keyState(provider.get()) == KeyState.STORED && !replacing.get(),
        provider,
        storedEnds,
        replacing);
  }

  public ObservableStringValue storedKeyText() {
    return string(
        () ->
            shell.format("settings.key.stored", storedEnds.get().getOrDefault(provider.get(), "")),
        provider,
        storedEnds);
  }

  public ObservableStringValue replaceKeyText() {
    return shell.text("settings.key.replace");
  }

  public ObservableStringValue deleteKeyText() {
    return shell.text("settings.key.delete");
  }

  public ObservableBooleanValue keepStoredKeyShown() {
    return Bindings.createBooleanBinding(
        () -> replacing.get() && keyState(provider.get()) == KeyState.STORED,
        provider,
        storedEnds,
        replacing);
  }

  public ObservableStringValue keepStoredKeyText() {
    return shell.text("settings.key.keepStored");
  }

  public ObservableBooleanValue keyFieldShown() {
    return Bindings.createBooleanBinding(
        () ->
            takesKey(provider.get())
                && (keyState(provider.get()) != KeyState.STORED || replacing.get()),
        provider,
        storedEnds,
        replacing);
  }

  public boolean keyFieldEnabled() {
    return keys.available();
  }

  public StringProperty keyProperty() {
    return key;
  }

  public ObservableStringValue keyPrompt() {
    return string(
        () -> {
          if (!keys.available()) {
            return shell.format("settings.key.prompt.noStore");
          }
          return keyState(provider.get()) == KeyState.ENVIRONMENT
              ? shell.format("settings.key.prompt.environment")
              : shell.format("settings.key.prompt");
        },
        provider,
        storedEnds);
  }

  public ObservableStringValue keyCaption() {
    return string(
        () -> {
          ModelConfig.Provider chosen = provider.get();
          KeyState state = keyState(chosen);
          if (state == KeyState.STORED && !replacing.get()) {
            return shell.format("settings.key.storedCaption");
          }
          if (state == KeyState.ENVIRONMENT) {
            return shell.format("settings.key.caption.environment", chosen.keyVariable());
          }
          if (!keys.available()) {
            return shell.format("settings.key.caption.noStore", chosen.keyVariable());
          }
          return chosen == ModelConfig.Provider.OPENAI_COMPATIBLE
              ? shell.format("settings.key.caption")
                  + " "
                  + shell.format("settings.key.caption.optional")
              : shell.format("settings.key.caption");
        },
        provider,
        storedEnds,
        replacing);
  }

  public ObservableStringValue keyRefusal() {
    return string(
        () ->
            refused.get().contains(API_KEY)
                ? shell.format("settings.key.refused", provider.get().keyVariable())
                : "",
        refused,
        provider);
  }

  public ObservableBooleanValue cloudShown() {
    return keyShown();
  }

  public ObservableStringValue cloudText() {
    return string(
        () ->
            switch (provider.get()) {
              case ANTHROPIC -> shell.format("settings.cloud.anthropic");
              case OPENAI_COMPATIBLE -> shell.format("settings.cloud.openAiCompatible");
              default -> "";
            },
        provider);
  }

  public ObservableStringValue saveText() {
    return string(
        () ->
            provider.get() == saved.get().provider() || provider.get() == ModelConfig.Provider.NONE
                ? shell.format("settings.save")
                : shell.format("settings.saveAndUse", providerName(provider.get())),
        provider,
        saved);
  }

  public String saveKey() {
    return SAVE_KEY;
  }

  public ObservableStringValue testText() {
    return shell.text("settings.test");
  }

  public String testKey() {
    return TEST_KEY;
  }

  public ObservableBooleanValue testDisabled() {
    return offShown();
  }

  public ObservableBooleanValue testShown() {
    return test.isNotNull();
  }

  public ObservableBooleanValue testRunning() {
    return Bindings.createBooleanBinding(() -> stageOf(test.get()) == Stage.LOADING, test);
  }

  public ObservableBooleanValue testPassed() {
    return Bindings.createBooleanBinding(
        () -> {
          Listing shown = test.get();
          return shown != null
              && shown.stage() == Stage.LISTED
              && (shown.connection().name().isEmpty() || hasName(shown));
        },
        test);
  }

  public ObservableStringValue testResult() {
    return string(
        () -> {
          Listing shown = test.get();
          if (shown == null) {
            return "";
          }
          ModelConfig tested = shown.connection();
          return switch (shown.stage()) {
            case NOTHING -> "";
            case LOADING -> shell.format("settings.test.running");
            case LISTED -> {
              String named = providerName(tested.provider());
              if (tested.name().isEmpty()) {
                yield shell.count("settings.test.count", shown.names().size(), named);
              }
              yield hasName(shown)
                  ? shell.format("settings.test.there", named, tested.name())
                  : shell.cause(
                      new ModelException(
                          tested.name(), ModelException.Reason.NO_SUCH_MODEL, tested));
            }
            case FAILED -> shell.cause(Objects.requireNonNull(shown.failure()));
            case NEEDS_KEY -> shell.format("settings.models.needKey");
            case NEEDS_ADDRESS -> shell.format("settings.models.needAddress");
          };
        },
        test);
  }

  public ObservableBooleanValue resultShown() {
    return result.isNotNull();
  }

  public ObservableBooleanValue resultSaved() {
    return Bindings.createBooleanBinding(
        () -> {
          Result shown = result.get();
          return shown != null && shown.saved();
        },
        result);
  }

  public ObservableStringValue resultText() {
    return string(
        () -> {
          Result shown = result.get();
          return shown == null ? "" : shown.text().get();
        },
        result);
  }

  public ObservableBooleanValue bannerShown() {
    return unread.isNotNull();
  }

  public ObservableStringValue bannerTitle() {
    return string(
        () ->
            unreadText(file ->
                shell.format(
                    "settings.unread.title",
                    Objects.requireNonNullElse(file.path().getFileName(), file.path()))),
        unread);
  }

  public ObservableStringValue bannerProblem() {
    return string(() -> unreadText(Unread::problem), unread);
  }

  public ObservableStringValue bannerText() {
    return shell.text("settings.unread.text");
  }

  public ObservableStringValue bannerPath() {
    return string(() -> unreadText(file -> file.path().toString()), unread);
  }

  public ObservableBooleanValue leaveQuestionShown() {
    return leaving;
  }

  public ObservableStringValue leaveQuestion() {
    return shell.text("settings.leave.question");
  }

  public ObservableStringValue keepEditingText() {
    return shell.text("settings.leave.keepEditing");
  }

  public ObservableStringValue discardText() {
    return shell.text("settings.leave.discard");
  }

  private void reset() {
    fill(saved.get());
    refused.set(List.of());
    result.set(null);
    leaving.set(false);
    test.set(null);
    testRequests++;
  }

  private ModelConfig edited() {
    return new ModelConfig(
        provider.get(),
        address.get().strip(),
        name.get().strip(),
        Objects.requireNonNullElse(seconds(timeout.get()), saved.get().timeout()));
  }

  private Optional<String> typedKey() {
    return Optional.of(key.get().strip()).filter(typed -> !typed.isEmpty());
  }

  private Optional<Listing> missing(ModelConfig config) {
    if (config.provider() == ModelConfig.Provider.NONE
        || config.provider() == ModelConfig.Provider.MOCK) {
      return Optional.of(Listing.NOTHING);
    }
    if (config.address().isEmpty()) {
      return Optional.of(new Listing(Stage.NEEDS_ADDRESS, List.of(), null, config));
    }
    if (config.provider() == ModelConfig.Provider.ANTHROPIC
        && typedKey().isEmpty()
        && keyState(config.provider()) == KeyState.NONE) {
      return Optional.of(new Listing(Stage.NEEDS_KEY, List.of(), null, config));
    }
    return Optional.empty();
  }

  private void ask(
      ModelCatalog catalog, Consumer<List<String>> listed, Consumer<ModelException> failed) {
    background.execute(() -> {
      try {
        List<String> names = List.copyOf(catalog.models());
        uiThread.execute(() -> listed.accept(names));
      } catch (ModelException failure) {
        uiThread.execute(() -> failed.accept(failure));
      }
    });
  }

  private static boolean hasName(Listing shown) {
    return shown.names().contains(shown.connection().name());
  }

  private static @Nullable Stage stageOf(@Nullable Listing shown) {
    return shown == null ? null : shown.stage();
  }

  private void fill(ModelConfig config) {
    provider.set(config.provider());
    address.set(config.endpoint());
    name.set(config.name());
    timeout.set(String.valueOf(config.timeout().toSeconds()));
    key.set("");
    replacing.set(false);
    storedEnds.set(readStoredEnds());
  }

  private boolean changed() {
    ModelConfig file = saved.get();
    return provider.get() != file.provider()
        || !address.get().strip().equals(file.endpoint())
        || !name.get().strip().equals(file.name())
        || !timeout.get().strip().equals(String.valueOf(file.timeout().toSeconds()))
        || !key.get().isBlank();
  }

  private Map<ModelConfig.Provider, String> readStoredEnds() {
    Map<ModelConfig.Provider, String> ends = new EnumMap<>(ModelConfig.Provider.class);
    for (ModelConfig.Provider keyed : ModelConfig.Provider.values()) {
      if (takesKey(keyed)) {
        keys.read(keyed)
            .map(String::strip)
            .filter(stored -> !stored.isEmpty())
            .ifPresent(stored ->
                ends.put(
                    keyed, stored.substring(Math.max(0, stored.length() - SHOWN_KEY_CHARACTERS))));
      }
    }
    return Map.copyOf(ends);
  }

  private KeyState keyState(ModelConfig.Provider keyed) {
    if (!takesKey(keyed)) {
      return KeyState.NOT_NEEDED;
    }
    if (storedEnds.get().containsKey(keyed)) {
      return KeyState.STORED;
    }
    String variable = environment.apply(keyed.keyVariable());
    return variable == null || variable.isBlank() ? KeyState.NONE : KeyState.ENVIRONMENT;
  }

  private static boolean takesKey(ModelConfig.Provider keyed) {
    return keyed == ModelConfig.Provider.ANTHROPIC
        || keyed == ModelConfig.Provider.OPENAI_COMPATIBLE;
  }

  private String keyLine(ModelConfig.Provider keyed) {
    return switch (keyState(keyed)) {
      case NOT_NEEDED -> shell.format("settings.noKeyNeeded");
      case STORED -> shell.format("settings.key.stored", storedEnds.get().getOrDefault(keyed, ""));
      case ENVIRONMENT -> shell.format("settings.key.fromEnvironment");
      case NONE ->
          keyed == ModelConfig.Provider.ANTHROPIC
              ? shell.format("settings.key.none")
              : shell.format("settings.key.noneOptional");
    };
  }

  private static String message(Exception e) {
    return Objects.requireNonNullElse(e.getMessage(), e.toString());
  }

  private static @Nullable Duration seconds(String text) {
    String digits = text.strip();
    if (!WHOLE_SECONDS.matcher(digits).matches() || Long.parseLong(digits) == 0) {
      return null;
    }
    return Duration.ofSeconds(Long.parseLong(digits));
  }

  private String savedText(ModelConfig config) {
    return config.provider() == ModelConfig.Provider.NONE
        ? shell.format("settings.saved.off")
        : shell.format("settings.saved", config.name(), providerName(config.provider()));
  }

  private String providerName(ModelConfig.Provider named) {
    return shell.format(
        switch (named) {
          case NONE -> "settings.provider.none";
          case MOCK -> "settings.provider.mock";
          case OLLAMA -> "ai.provider.ollama";
          case ANTHROPIC -> "ai.provider.anthropic";
          case OPENAI_COMPATIBLE -> "settings.provider.openAiCompatible";
        });
  }

  private static String descriptionKey(ModelConfig.Provider described) {
    return switch (described) {
      case NONE -> "settings.none.description";
      case MOCK -> "settings.mock.description";
      case OLLAMA -> "settings.ollama.description";
      case ANTHROPIC -> "settings.anthropic.description";
      case OPENAI_COMPATIBLE -> "settings.openAiCompatible.description";
    };
  }

  private ObservableObjectValue<List<String>> captions(ModelConfig.Provider shown) {
    return Bindings.createObjectBinding(
        () -> {
          List<String> lines = new ArrayList<>();
          ModelConfig active = saved.get();
          boolean inUse = active.provider() == shown;
          if (inUse) {
            lines.add(
                shown == ModelConfig.Provider.NONE
                    ? shell.format("settings.inUse")
                    : shell.format("settings.inUse.name", active.name()));
          }
          if (shown == ModelConfig.Provider.NONE && !inUse) {
            lines.add(shell.format("settings.none.description"));
          }
          if (shown != ModelConfig.Provider.NONE) {
            lines.add(keyLine(shown));
          }
          return List.copyOf(lines);
        },
        saved,
        storedEnds,
        shell.languageProperty());
  }

  private static String key(ModelConfig.Provider keyed) {
    return keyed.name().toLowerCase(Locale.ROOT);
  }

  private ObservableStringValue refusal(String key, String messageKey) {
    return string(() -> refused.get().contains(key) ? shell.format(messageKey) : "", refused);
  }

  private String unreadText(Function<Unread, String> text) {
    Unread shown = unread.get();
    return shown == null ? "" : text.apply(shown);
  }

  private ObservableStringValue string(Supplier<String> text, Observable... dependencies) {
    Observable[] all = new Observable[dependencies.length + 1];
    all[0] = shell.languageProperty();
    System.arraycopy(dependencies, 0, all, 1, dependencies.length);
    return Bindings.createStringBinding(text::get, all);
  }

  private enum KeyState {
    NOT_NEEDED,
    STORED,
    ENVIRONMENT,
    NONE
  }

  private record Result(boolean saved, Supplier<String> text) {}

  private enum Stage {
    NOTHING,
    LOADING,
    LISTED,
    FAILED,
    NEEDS_KEY,
    NEEDS_ADDRESS
  }

  private record Listing(
      Stage stage, List<String> names, @Nullable ModelException failure, ModelConfig connection) {

    static final Listing NOTHING = new Listing(Stage.NOTHING, List.of(), null, NO_CONNECTION);
    static final Listing LOADING = new Listing(Stage.LOADING, List.of(), null, NO_CONNECTION);
  }

  private record Unread(Path path, String problem) {}
}
