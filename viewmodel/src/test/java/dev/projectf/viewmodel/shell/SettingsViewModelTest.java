package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.config.ConfigException;
import dev.projectf.core.library.Card;
import dev.projectf.core.library.CardFormat;
import dev.projectf.core.library.DemoLibrary;
import dev.projectf.core.library.LibraryScanner;
import dev.projectf.core.model.CredentialStore;
import dev.projectf.core.model.FollowUp;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import dev.projectf.core.model.Recording;
import dev.projectf.core.model.VoiceEvaluation;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Function;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class SettingsViewModelTest {

  private static final Card MEMORY =
      new Card("What is the heap?", "Shared memory", "Memory", List.of("Java", "JVM"));
  private static final ModelConfig OFF =
      new ModelConfig(ModelConfig.Provider.NONE, "", "", Duration.ofMinutes(2));
  private static final ModelConfig OLLAMA =
      new ModelConfig(ModelConfig.Provider.OLLAMA, "", "qwen3.5:9b", Duration.ofMinutes(2));
  private static final ModelConfig ANTHROPIC =
      new ModelConfig(
          ModelConfig.Provider.ANTHROPIC, "", "claude-sonnet-5-5", Duration.ofMinutes(2));
  private static final String ANTHROPIC_VARIABLE = "FLASHCARDS_ANTHROPIC_API_KEY";

  private final ShellViewModel shell =
      new ShellViewModel(Locale.ENGLISH, () -> ColourMode.LIGHT, () -> {});
  private final List<Runnable> requests = new ArrayList<>();
  private final AiPanelViewModel ai =
      new AiPanelViewModel(
          shell,
          Model.none(),
          Model.mock(Duration.ZERO),
          Runnable::run,
          requests::add,
          () -> Instant.EPOCH);
  private final RoundViewModel round =
      new RoundViewModel(
          shell, () -> Instant.EPOCH, new RoundSummaryViewModel(shell, () -> Instant.EPOCH), ai);
  private final HomeViewModel home =
      new HomeViewModel(
          shell,
          new SessionSetupViewModel(
              shell,
              LibraryScanner.fileTree(CardFormat.provisional(), Locale.ENGLISH),
              (title, start) -> Optional.empty(),
              Runnable::run,
              Runnable::run,
              new Random(1),
              round),
          (title, start) -> Optional.empty(),
          Path.of("home"),
          DemoLibrary.bundled());
  private final List<ModelConfig> written = new ArrayList<>();
  private @Nullable ConfigException writeFailure;
  private final List<String> events = new ArrayList<>();
  private final Map<String, String> environment = new HashMap<>();
  private final Keys keys = new Keys(events);
  private final List<Runnable> lists = new ArrayList<>();
  private final List<String> asked = new ArrayList<>();
  private List<String> served = List.of("qwen3.5:9b", "gemma4:26b");
  private @Nullable ModelException listFailure;

  @Test
  void theModelCaptionShowsEachStateOfTheList() {
    SettingsViewModel settings = settings(OLLAMA);
    List<Caption> shown = new ArrayList<>();
    shell.openSettings();
    shown.add(caption(settings));
    runLists();
    shown.add(caption(settings));
    served = List.of("a", "b", "c");
    shell.selectLanguage(Language.POLISH);
    settings.reloadModels();
    runLists();
    shown.add(caption(settings));
    shell.selectLanguage(Language.ENGLISH);
    listFailure =
        new ModelException(
            "Connection refused",
            ModelException.Reason.NOT_REACHABLE,
            new ModelConfig(ModelConfig.Provider.OLLAMA, "", "qwen3.5:9b", Duration.ofMinutes(2)));
    settings.reloadModels();
    runLists();
    shown.add(caption(settings));
    settings.choose(ModelConfig.Provider.ANTHROPIC);
    shown.add(caption(settings));
    settings.choose(ModelConfig.Provider.OPENAI_COMPATIBLE);
    shown.add(caption(settings));

    assertThat(shown)
        .extracting(Caption::loading, Caption::failed, Caption::text, Caption::names)
        .containsExactly(
            tuple(true, false, "Loading the Models…", List.of()),
            tuple(false, false, "2 Models on Ollama", List.of("qwen3.5:9b", "gemma4:26b")),
            tuple(false, false, "3 Modele w Ollama", List.of("a", "b", "c")),
            tuple(
                false,
                true,
                "Ollama is not reachable at http://localhost:11434/v1."
                    + " Type the Model's name by hand.",
                List.of()),
            tuple(false, false, "Enter the API key to list the Models.", List.of()),
            tuple(false, false, "Enter the address to list the server's Models.", List.of()));
  }

  @Test
  void aReplyToAnOlderListRequestIsDropped() {
    SettingsViewModel settings = settings(OLLAMA);
    shell.openSettings();
    served = List.of("newer");
    settings.reloadModels();
    lists.get(1).run();
    lists.get(0).run();

    assertThat(List.of(caption(settings)))
        .extracting(Caption::text, Caption::names)
        .containsExactly(tuple("1 Model on Ollama", List.of("newer")));
  }

  @Test
  void theListIsAskedForOnEachTrigger() {
    keys.keys.put(ModelConfig.Provider.ANTHROPIC, "sk-ant-stored-ab12");
    SettingsViewModel settings = settings(OLLAMA);
    shell.openSettings();
    settings.choose(ModelConfig.Provider.OPENAI_COMPATIBLE);
    settings.addressProperty().set("http://localhost:1234/v1");
    settings.addressEntered();
    settings.keyLeft();
    settings.keyProperty().set("lm-typed");
    settings.keyLeft();
    settings.choose(ModelConfig.Provider.ANTHROPIC);
    settings.reloadModels();

    assertThat(asked)
        .containsExactly(
            "OLLAMA http://localhost:11434/v1 -",
            "OPENAI_COMPATIBLE http://localhost:1234/v1 -",
            "OPENAI_COMPATIBLE http://localhost:1234/v1 lm-typed",
            "ANTHROPIC https://api.anthropic.com/v1/ -",
            "ANTHROPIC https://api.anthropic.com/v1/ -");
  }

  @Test
  void theConnectionTestShowsEachResult() {
    keys.keys.put(ModelConfig.Provider.ANTHROPIC, "sk-ant-wrong");
    SettingsViewModel settings = settings(OLLAMA);
    shell.openSettings();
    runLists();
    List<TestLine> shown = new ArrayList<>();
    shell.press("Ctrl+T", true);
    shown.add(testLine(settings));
    runLists();
    shown.add(testLine(settings));
    settings.nameProperty().set("");
    settings.testConnection();
    runLists();
    shown.add(testLine(settings));
    settings.nameProperty().set("llama3");
    settings.testConnection();
    runLists();
    shown.add(testLine(settings));
    settings.choose(ModelConfig.Provider.ANTHROPIC);
    runLists();
    listFailure = new ModelException("401", ModelException.Reason.KEY_REJECTED, ANTHROPIC);
    settings.testConnection();
    runLists();
    shown.add(testLine(settings));
    settings.choose(ModelConfig.Provider.NONE);
    settings.testConnection();
    shown.add(testLine(settings));

    assertThat(shown)
        .extracting(
            TestLine::shown, TestLine::running, TestLine::passed, TestLine::text, TestLine::off)
        .containsExactly(
            tuple(true, true, false, "Testing…", false),
            tuple(true, false, true, "Connected to Ollama: qwen3.5:9b is there.", false),
            tuple(true, false, true, "Connected to Ollama: 2 Models.", false),
            tuple(true, false, false, "Ollama has no Model named llama3.", false),
            tuple(true, false, false, "Anthropic rejected the API key.", false),
            tuple(false, false, false, "", true));
  }

  @Test
  void theListAndTheKeyFieldShowEachKeyStateAndTheCloudLine() {
    keys.keys.put(ModelConfig.Provider.ANTHROPIC, "sk-ant-api03-secret-ab12");
    environment.put("FLASHCARDS_OPENAI_COMPATIBLE_API_KEY", "lm-studio");
    SettingsViewModel withKeys = settings(OLLAMA);
    List<List<String>> listWithKeys = captions(withKeys);
    List<KeyField> fields = new ArrayList<>();
    for (ModelConfig.Provider shown :
        List.of(
            ModelConfig.Provider.OLLAMA,
            ModelConfig.Provider.ANTHROPIC,
            ModelConfig.Provider.OPENAI_COMPATIBLE)) {
      withKeys.choose(shown);
      fields.add(keyField(withKeys));
    }
    keys.keys.clear();
    environment.clear();
    SettingsViewModel noKeys = settings(OLLAMA);
    noKeys.choose(ModelConfig.Provider.ANTHROPIC);
    fields.add(keyField(noKeys));
    noKeys.choose(ModelConfig.Provider.OPENAI_COMPATIBLE);
    fields.add(keyField(noKeys));

    assertThat(List.of(listWithKeys, captions(noKeys)))
        .extracting(lines -> lines.get(2), lines -> lines.get(3))
        .containsExactly(
            tuple(List.of("Key stored (…ab12)"), List.of("Key from the environment")),
            tuple(List.of("No key yet"), List.of("No key (optional)")));
    assertThat(fields)
        .extracting(
            KeyField::shown,
            KeyField::stored,
            KeyField::fieldShown,
            KeyField::prompt,
            KeyField::caption,
            KeyField::cloud)
        .containsExactly(
            tuple(false, "", false, "", "", ""),
            tuple(
                true,
                "Key stored (…ab12)",
                false,
                "",
                "Kept in Windows Credential Manager, never in config.properties.",
                "The Card's question and answer are sent to Anthropic."),
            tuple(
                true,
                "",
                true,
                "Paste a key to store it here",
                "Using FLASHCARDS_OPENAI_COMPATIBLE_API_KEY from the environment."
                    + " A key stored here wins over it.",
                "The Card's question and answer are sent to the server at this address."),
            tuple(
                true,
                "",
                true,
                "Paste the API key",
                "Saved to Windows Credential Manager on Save, never to config.properties.",
                "The Card's question and answer are sent to Anthropic."),
            tuple(
                true,
                "",
                true,
                "Paste the API key",
                "Saved to Windows Credential Manager on Save, never to config.properties."
                    + " Optional: LM Studio and llama.cpp need none.",
                "The Card's question and answer are sent to the server at this address."));
  }

  @Test
  void aSystemWithNoCredentialStoreDisablesTheFieldAndNamesTheVariable() {
    keys.available = false;
    SettingsViewModel settings = settings(OFF);
    settings.choose(ModelConfig.Provider.ANTHROPIC);
    settings.nameProperty().set("claude-sonnet-5-5");
    settings.save();
    KeyField none = keyField(settings);
    environment.put(ANTHROPIC_VARIABLE, "sk-ant-from-env");
    SettingsViewModel fromVariable = settings(OFF);
    fromVariable.choose(ModelConfig.Provider.ANTHROPIC);

    assertThat(List.of(none, keyField(fromVariable)))
        .extracting(KeyField::enabled, KeyField::prompt, KeyField::caption, KeyField::refusal)
        .containsExactly(
            tuple(
                false,
                "No credential store on this system",
                "This system has no credential store. Set FLASHCARDS_ANTHROPIC_API_KEY and start"
                    + " the app again.",
                "Enter an API key, or set FLASHCARDS_ANTHROPIC_API_KEY."),
            tuple(
                false,
                "No credential store on this system",
                "Using FLASHCARDS_ANTHROPIC_API_KEY from the environment."
                    + " A key stored here wins over it.",
                ""));
    assertThat(written).isEmpty();
  }

  @Test
  void anthropicWithoutAKeyIsRefusedAndOpenAiCompatibleSavesWithout() {
    SettingsViewModel settings = settings(OFF);
    settings.choose(ModelConfig.Provider.ANTHROPIC);
    settings.nameProperty().set("claude-sonnet-5-5");
    settings.save();
    List<String> anthropic = List.of(settings.keyRefusal().get(), settings.resultText().get());
    settings.choose(ModelConfig.Provider.OPENAI_COMPATIBLE);
    settings.addressProperty().set("http://localhost:1234/v1");
    settings.nameProperty().set("gemma");
    settings.save();

    assertThat(anthropic)
        .containsExactly(
            "Enter an API key, or set FLASHCARDS_ANTHROPIC_API_KEY.",
            "Nothing saved: fix the marked fields.");
    assertThat(List.of(settings.keyRefusal().get(), settings.resultText().get()))
        .containsExactly("", "Saved. AI actions now use gemma on OpenAI-compatible.");
    assertThat(events).containsExactly("file OPENAI_COMPATIBLE", "swap gemma");
  }

  @Test
  void saveWritesTheFileThenTheKeyThenSwapsAndAFailedKeyWriteSwapsNothing() {
    SettingsViewModel settings = settings(OFF);
    startSession();
    shell.openSettings();
    settings.choose(ModelConfig.Provider.ANTHROPIC);
    settings.nameProperty().set("claude-sonnet-5-5");
    settings.keyProperty().set(" sk-ant-api03-typed-wxyz ");
    keys.failure = new IOException("Access is denied");
    settings.save();
    List<String> failed = List.copyOf(events);
    String failedText = settings.resultText().get();
    boolean connectedAfterFailure = ai.connected().get();
    keys.failure = null;
    settings.save();

    assertThat(failed).containsExactly("file ANTHROPIC");
    assertThat(List.of(failedText, String.valueOf(connectedAfterFailure)))
        .containsExactly(
            "The key was not stored: Access is denied. The Model in use did not change.", "false");
    assertThat(events)
        .containsExactly(
            "file ANTHROPIC", "file ANTHROPIC", "key ANTHROPIC", "swap claude-sonnet-5-5");
    assertThat(
            List.of(
                settings.resultText().get(),
                keyField(settings).stored(),
                settings.keyProperty().get(),
                String.valueOf(ai.connected().get())))
        .containsExactly(
            "Saved. AI actions now use claude-sonnet-5-5 on Anthropic.",
            "Key stored (…wxyz)",
            "",
            "true");
  }

  @Test
  void replaceTypesANewKeyThatCountsAsAChangeAndKeepTheStoredKeyGoesBack() {
    keys.keys.put(ModelConfig.Provider.ANTHROPIC, "sk-ant-api03-secret-ab12");
    SettingsViewModel settings = settings(ANTHROPIC);
    shell.openSettings();
    settings.replaceKey();
    KeyField replacing = keyField(settings);
    settings.keyProperty().set("sk-ant-api03-other-wxyz");
    settings.leave();
    boolean asked = settings.leaveQuestionShown().get();
    settings.keepEditing();
    settings.keepStoredKey();
    KeyField kept = keyField(settings);
    settings.replaceKey();
    settings.keyProperty().set("sk-ant-api03-other-wxyz");
    settings.choose(ModelConfig.Provider.OPENAI_COMPATIBLE);
    String afterSwitch = settings.keyProperty().get();

    assertThat(List.of(replacing, kept))
        .extracting(KeyField::stored, KeyField::fieldShown, KeyField::keepShown, KeyField::typed)
        .containsExactly(tuple("", true, true, ""), tuple("Key stored (…ab12)", false, false, ""));
    assertThat(List.of(String.valueOf(asked), afterSwitch)).containsExactly("true", "");
    assertThat(keys.keys).containsEntry(ModelConfig.Provider.ANTHROPIC, "sk-ant-api03-secret-ab12");
  }

  @Test
  void deleteRemovesTheStoredKeyAtOnceAndFallsBackToTheVariable() {
    keys.keys.put(ModelConfig.Provider.ANTHROPIC, "sk-ant-api03-secret-ab12");
    environment.put(ANTHROPIC_VARIABLE, "sk-ant-from-env");
    SettingsViewModel settings = settings(ANTHROPIC);
    settings.deleteKey();
    KeyField fromVariable = keyField(settings);
    List<String> listFromVariable = captions(settings).get(2);
    environment.clear();
    shell.openSettings();

    assertThat(List.of(fromVariable, keyField(settings)))
        .extracting(KeyField::stored, KeyField::fieldShown, KeyField::prompt, KeyField::caption)
        .containsExactly(
            tuple(
                "",
                true,
                "Paste a key to store it here",
                "Using FLASHCARDS_ANTHROPIC_API_KEY from the environment."
                    + " A key stored here wins over it."),
            tuple(
                "",
                true,
                "Paste the API key",
                "Saved to Windows Credential Manager on Save, never to config.properties."));
    assertThat(listFromVariable)
        .containsExactly("In use · claude-sonnet-5-5", "Key from the environment");
    assertThat(List.of(events, captions(settings).get(2)))
        .containsExactly(
            List.of("delete ANTHROPIC"), List.of("In use · claude-sonnet-5-5", "No key yet"));
  }

  @Test
  void fiveWaysLeadToSettingsWhichHidesTheGearAndBackReturnsWhereItCameFrom() {
    SettingsViewModel settings = settings(OFF);
    shell.declareShortcuts(Screen.HOME, home.shortcuts());
    List<Way> seen = new ArrayList<>();

    shell.press("4", false);
    seen.add(way("Home row 4"));
    shell.back();
    shell.openSettings();
    seen.add(way("top-bar gear"));
    shell.back();
    startSession();
    shell.press("Ctrl+,", true);
    seen.add(way("Ctrl+, while typing"));
    shell.back();
    seen.add(way("back"));
    shell.open(Screen.HOME);
    home.warnModelConfig("config.properties: model.name is blank");
    home.settings();
    seen.add(way("Home toast"));
    shell.back();
    startSession();
    ai.openSettings();
    seen.add(way("AI panel"));

    assertThat(seen)
        .extracting(Way::screen, Way::title, Way::gearShown)
        .containsExactly(
            tuple(Screen.SETTINGS, "Settings", false),
            tuple(Screen.SETTINGS, "Settings", false),
            tuple(Screen.SETTINGS, "Settings", false),
            tuple(Screen.ROUND, "Review", true),
            tuple(Screen.SETTINGS, "Settings", false),
            tuple(Screen.SETTINGS, "Settings", false));
    assertThat(List.of(home.settingsKey(), home.exitKey(), settings.heading().get()))
        .containsExactly("4", "5", "Model connection");
  }

  @Test
  void theListShowsTheProviderInUseAndSwitchingResetsTheAddressAndTheName() {
    SettingsViewModel settings = settings(OLLAMA);
    settings.addressProperty().set("http://box:11434/v1");
    Form before = form(settings);

    settings.choose(ModelConfig.Provider.OPENAI_COMPATIBLE);

    assertThat(List.of(before, form(settings)))
        .extracting(
            Form::provider, Form::address, Form::name, Form::timeout, Form::prompt, Form::caption)
        .containsExactly(
            tuple(
                "Ollama",
                "http://box:11434/v1",
                "qwen3.5:9b",
                "120",
                "http://localhost:11434/v1",
                "Blank uses Ollama's default."),
            tuple(
                "OpenAI-compatible",
                "",
                "",
                "120",
                "http://localhost:1234/v1",
                "The server's /v1 address, as LM Studio or llama.cpp shows it."));
    assertThat(settings.rows())
        .extracting(row -> row.name().get(), row -> row.captions().get(), row -> row.inUse().get())
        .containsExactly(
            tuple("Off", List.of("AI actions are off"), false),
            tuple("Ollama", List.of("In use · qwen3.5:9b", "No key needed"), true),
            tuple("Anthropic", List.of("No key yet"), false),
            tuple("OpenAI-compatible", List.of("No key (optional)"), false));
    assertThat(settings.activeText().get()).isEqualTo("Now: Ollama · qwen3.5:9b");
  }

  @Test
  void aRefusedSaveMarksEachFieldAndWritesNothing() {
    SettingsViewModel settings = settings(OFF);
    shell.openSettings();
    settings.choose(ModelConfig.Provider.OPENAI_COMPATIBLE);
    settings.timeoutProperty().set("0");

    shell.press("Ctrl+S", true);

    assertThat(
            List.of(
                settings.addressRefusal().get(),
                settings.nameRefusal().get(),
                settings.timeoutRefusal().get(),
                settings.resultText().get()))
        .containsExactly(
            "Enter the server's address.",
            "Choose or type a Model.",
            "Whole seconds, above 0.",
            "Nothing saved: fix the marked fields.");
    assertThat(List.of(settings.resultSaved().get(), written.isEmpty(), ai.connected().get()))
        .containsExactly(false, true, false);
  }

  @Test
  void saveWritesThenSwapsTheSessionModelAndARunningRequestLandsOnTheOldModel() {
    SettingsViewModel settings = settings(OFF);
    startSession();
    boolean connectedBefore = ai.connected().get();
    shell.openSettings();
    settings.choose(ModelConfig.Provider.OLLAMA);
    settings.nameProperty().set("qwen3.5:9b");
    settings.save();
    String firstSaved = settings.resultText().get();
    shell.back();
    boolean connectedAfter = ai.connected().get();
    shell.press("Space", false);
    ai.run(AiAction.MNEMONIC);
    shell.openSettings();
    settings.nameProperty().set("llama3");
    settings.save();
    shell.back();

    List.copyOf(requests).forEach(Runnable::run);

    assertThat(List.of(connectedBefore, connectedAfter)).containsExactly(false, true);
    assertThat(written)
        .extracting(ModelConfig::provider, ModelConfig::name)
        .containsExactly(
            tuple(ModelConfig.Provider.OLLAMA, "qwen3.5:9b"),
            tuple(ModelConfig.Provider.OLLAMA, "llama3"));
    assertThat(List.of(firstSaved, ai.mnemonic().get(), settings.activeText().get()))
        .containsExactly(
            "Saved. AI actions now use qwen3.5:9b on Ollama.",
            "qwen3.5:9b: mnemonic",
            "Now: Ollama · llama3");
  }

  @Test
  void aFailedWriteKeepsTheFormSwapsNothingAndShowsThePath() {
    SettingsViewModel settings = settings(OFF);
    writeFailure = new ConfigException("Cannot write C:\\app\\config.properties: Access is denied");
    settings.choose(ModelConfig.Provider.OLLAMA);
    settings.nameProperty().set("qwen3.5:9b");

    settings.save();

    assertThat(
            List.of(
                settings.resultText().get(),
                form(settings).provider(),
                settings.nameProperty().get(),
                settings.activeText().get()))
        .containsExactly(
            "Cannot write C:\\app\\config.properties: Access is denied. Nothing changed.",
            "Ollama",
            "qwen3.5:9b",
            "Now: off. Only the Demo session has AI replies.");
    assertThat(List.of(settings.resultSaved().get(), ai.connected().get()))
        .containsExactly(false, false);
  }

  @Test
  void aFileThatDidNotBindShowsTheBannerUntilASaveRemovesItAndHomesToast() {
    SettingsViewModel settings = settings(OFF);
    settings.warnUnreadFile(Path.of("app", "config.properties"), "Unknown key model.provder");
    home.warnModelConfig("config.properties: Unknown key model.provder");
    Banner before = banner(settings);

    settings.save();

    assertThat(List.of(before, banner(settings)))
        .extracting(Banner::shown, Banner::title, Banner::problem, Banner::toast)
        .containsExactly(
            tuple(true, "config.properties could not be read", "Unknown key model.provder", true),
            tuple(false, "", "", false));
    assertThat(settings.resultText().get()).isEqualTo("Saved. AI actions are off.");
  }

  @Test
  void leavingWithChangesAsksAndDiscardLeavesWithTheFilesValues() {
    SettingsViewModel settings = settings(OLLAMA);
    shell.openSettings();
    shell.press("Esc", false);
    Screen unchangedLeft = shell.screenProperty().get();
    shell.openSettings();
    settings.nameProperty().set("llama3");
    List<Leave> seen = new ArrayList<>();

    shell.press("Esc", true);
    seen.add(leave(settings));
    settings.keepEditing();
    seen.add(leave(settings));
    shell.back();
    seen.add(leave(settings));
    settings.discard();
    seen.add(leave(settings));
    shell.openSettings();

    assertThat(unchangedLeft).isEqualTo(Screen.HOME);
    assertThat(seen)
        .extracting(Leave::asked, Leave::screen)
        .containsExactly(
            tuple(true, Screen.SETTINGS),
            tuple(false, Screen.SETTINGS),
            tuple(true, Screen.SETTINGS),
            tuple(false, Screen.HOME));
    assertThat(List.of(settings.nameProperty().get(), settings.leaveQuestion().get()))
        .containsExactly("qwen3.5:9b", "Discard the changes?");
  }

  @Test
  void saveNamesTheNewProviderAndTheOverlayListsLeaveAndSave() {
    environment.put(ANTHROPIC_VARIABLE, "sk-ant-from-env");
    SettingsViewModel settings = settings(OLLAMA);
    shell.openSettings();
    List<String> labels = new ArrayList<>();
    labels.add(settings.saveText().get());

    settings.choose(ModelConfig.Provider.ANTHROPIC);
    labels.add(settings.saveText().get());
    settings.nameProperty().set("claude-sonnet-5-5");
    settings.save();
    labels.add(settings.saveText().get());

    assertThat(labels).containsExactly("Save", "Save and use Anthropic", "Save");
    assertThat(shell.overlayHints().getValue())
        .extracting(ShortcutHint::label)
        .contains("Open Settings", "Leave Settings", "Save", "Test connection");
  }

  private SettingsViewModel settings(ModelConfig saved) {
    Function<ModelConfig, Model> models = config -> new NamedModel(config.name());
    SettingsViewModel settings =
        new SettingsViewModel(
            shell,
            home,
            ai,
            config -> {
              if (writeFailure != null) {
                throw writeFailure;
              }
              written.add((ModelConfig) config);
              events.add("file " + ((ModelConfig) config).provider());
            },
            keys,
            environment::get,
            config -> {
              events.add("swap " + config.name());
              return models.apply(config);
            },
            (config, typed) -> {
              asked.add(
                  config.provider() + " " + config.address() + " " + (typed == null ? "-" : typed));
              List<String> names = served;
              ModelException failure = listFailure;
              return () -> {
                if (failure != null) {
                  throw failure;
                }
                return names;
              };
            },
            Runnable::run,
            lists::add,
            saved);
    shell.declareShortcuts(Screen.SETTINGS, settings.shortcuts());
    return settings;
  }

  private void runLists() {
    List<Runnable> queued = List.copyOf(lists);
    lists.clear();
    queued.forEach(Runnable::run);
  }

  private static Caption caption(SettingsViewModel settings) {
    return new Caption(
        settings.modelsLoading().get(),
        settings.modelsFailed().get(),
        settings.modelsCaption().get(),
        settings.modelNames().get());
  }

  private static TestLine testLine(SettingsViewModel settings) {
    return new TestLine(
        settings.testShown().get(),
        settings.testRunning().get(),
        settings.testPassed().get(),
        settings.testResult().get(),
        settings.testDisabled().get());
  }

  private record Caption(boolean loading, boolean failed, String text, List<String> names) {}

  private record TestLine(
      boolean shown, boolean running, boolean passed, String text, boolean off) {}

  private void startSession() {
    shell.open(Screen.SESSION_SETUP);
    round.start(() -> new Round(Mode.REVIEW, List.of(MEMORY)), false, 4, false);
  }

  private Way way(String label) {
    return new Way(
        label,
        shell.screenProperty().get(),
        shell.screenTitle().get(),
        shell.settingsVisible().get());
  }

  private static Form form(SettingsViewModel settings) {
    return new Form(
        settings.detailName().get(),
        settings.addressProperty().get(),
        settings.nameProperty().get(),
        settings.timeoutProperty().get(),
        settings.addressPrompt().get(),
        settings.addressCaption().get());
  }

  private Banner banner(SettingsViewModel settings) {
    return new Banner(
        settings.bannerShown().get(),
        settings.bannerTitle().get(),
        settings.bannerProblem().get(),
        home.modelConfigWarningShown().get());
  }

  private Leave leave(SettingsViewModel settings) {
    return new Leave(settings.leaveQuestionShown().get(), shell.screenProperty().get());
  }

  private static List<List<String>> captions(SettingsViewModel settings) {
    return settings.rows().stream().map(row -> row.captions().get()).toList();
  }

  private static KeyField keyField(SettingsViewModel settings) {
    boolean shown = settings.keyShown().get();
    return new KeyField(
        shown,
        shown && settings.storedKeyShown().get() ? settings.storedKeyText().get() : "",
        settings.keyFieldShown().get(),
        settings.keyFieldEnabled(),
        settings.keepStoredKeyShown().get(),
        settings.keyProperty().get(),
        settings.keyFieldShown().get() ? settings.keyPrompt().get() : "",
        shown ? settings.keyCaption().get() : "",
        settings.keyRefusal().get(),
        settings.cloudShown().get() ? settings.cloudText().get() : "");
  }

  private record KeyField(
      boolean shown,
      String stored,
      boolean fieldShown,
      boolean enabled,
      boolean keepShown,
      String typed,
      String prompt,
      String caption,
      String refusal,
      String cloud) {}

  private static final class Keys implements CredentialStore {

    private final Map<ModelConfig.Provider, String> keys =
        new EnumMap<>(ModelConfig.Provider.class);
    private final List<String> events;
    private boolean available = true;
    private @Nullable IOException failure;

    Keys(List<String> events) {
      this.events = events;
    }

    @Override
    public boolean available() {
      return available;
    }

    @Override
    public Optional<String> read(ModelConfig.Provider provider) {
      return Optional.ofNullable(keys.get(provider));
    }

    @Override
    public void save(ModelConfig.Provider provider, String key) throws IOException {
      if (failure != null) {
        throw failure;
      }
      keys.put(provider, key);
      events.add("key " + provider);
    }

    @Override
    public void delete(ModelConfig.Provider provider) {
      keys.remove(provider);
      events.add("delete " + provider);
    }
  }

  private record Way(String label, Screen screen, String title, boolean gearShown) {}

  private record Form(
      String provider,
      String address,
      String name,
      String timeout,
      String prompt,
      String caption) {}

  private record Banner(boolean shown, String title, String problem, boolean toast) {}

  private record Leave(boolean asked, Screen screen) {}

  private record NamedModel(String name) implements Model {

    @Override
    public boolean connected() {
      return true;
    }

    @Override
    public boolean evaluatesVoiceAnswers() {
      return false;
    }

    @Override
    public String condense(Card card) {
      return name + ": condensed";
    }

    @Override
    public String translate(Card card, Locale target) {
      return name + ": translated";
    }

    @Override
    public String mnemonic(Card card) {
      return name + ": mnemonic";
    }

    @Override
    public String followUp(Card card, List<FollowUp> earlier, String question) {
      return name + ": follow-up";
    }

    @Override
    public VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording)
        throws ModelException {
      throw new ModelException("Not asked in these tests");
    }
  }
}
