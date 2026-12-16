package dev.projectf.viewmodel.shell;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import dev.projectf.core.config.ConfigException;
import dev.projectf.core.library.Card;
import dev.projectf.core.library.CardFormat;
import dev.projectf.core.library.DemoLibrary;
import dev.projectf.core.library.LibraryScanner;
import dev.projectf.core.model.FollowUp;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import dev.projectf.core.model.Recording;
import dev.projectf.core.model.VoiceEvaluation;
import dev.projectf.core.round.Mode;
import dev.projectf.core.round.Round;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
            tuple("Anthropic", List.of(), false),
            tuple("OpenAI-compatible", List.of(), false));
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
        .contains("Open Settings", "Leave Settings", "Save");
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
            },
            models,
            saved);
    shell.declareShortcuts(Screen.SETTINGS, settings.shortcuts());
    return settings;
  }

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
