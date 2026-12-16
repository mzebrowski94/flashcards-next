package dev.projectf.viewmodel.shell;

import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import java.text.MessageFormat;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableDoubleValue;
import javafx.beans.value.ObservableStringValue;
import javafx.beans.value.ObservableValue;
import javafx.collections.FXCollections;
import javafx.collections.ObservableMap;
import org.jspecify.annotations.Nullable;

public final class ShellViewModel {

  private static final String BUNDLE = "dev.projectf.viewmodel.messages";
  private static final int MIN_ZOOM = 70;
  private static final int MAX_ZOOM = 200;
  private static final int ZOOM_STEP = 10;
  private static final int DEFAULT_ZOOM = 100;
  private static final String SETTINGS_KEY = "Ctrl+,";
  private static final StateStore NOTHING_STORED =
      new StateStore() {
        @Override
        public StoredState load() {
          return StoredState.NONE;
        }

        @Override
        public void save(StoredState state) {}
      };

  private final ReadOnlyObjectWrapper<Language> language = new ReadOnlyObjectWrapper<>();
  private final ReadOnlyObjectWrapper<ColourMode> colourMode = new ReadOnlyObjectWrapper<>();
  private final ReadOnlyIntegerWrapper zoom = new ReadOnlyIntegerWrapper();
  private final ReadOnlyObjectWrapper<Screen> screen = new ReadOnlyObjectWrapper<>(Screen.HOME);
  private final Deque<Screen> history = new ArrayDeque<>();
  private final ReadOnlyBooleanWrapper overlayVisible = new ReadOnlyBooleanWrapper();
  private final Runnable quit;
  private final Shortcut overlayShortcut;
  private final List<Shortcut> globalShortcuts;
  private final ObservableMap<Screen, List<Shortcut>> screenShortcuts =
      FXCollections.observableMap(new EnumMap<>(Screen.class));
  private final ObservableMap<Screen, String> titleKeys =
      FXCollections.observableMap(new EnumMap<>(Screen.class));
  private final Map<Screen, Runnable> backActions = new EnumMap<>(Screen.class);
  private final StateStore store;
  private final ReadOnlyObjectWrapper<StoredState> stored;

  public ShellViewModel(Locale systemLocale, SystemColourScheme systemColourScheme, Runnable quit) {
    this(systemLocale, systemColourScheme, quit, NOTHING_STORED);
  }

  public ShellViewModel(
      Locale systemLocale, SystemColourScheme systemColourScheme, Runnable quit, StateStore store) {
    this.store = store;
    stored = new ReadOnlyObjectWrapper<>(store.load());
    StoredState loaded = stored.get();
    language.set(loaded.language() == null ? Language.of(systemLocale) : loaded.language());
    colourMode.set(
        loaded.colourMode() == null ? systemColourScheme.colourMode() : loaded.colourMode());
    Integer zoomPercent = loaded.zoomPercent();
    zoom.set(zoomPercent == null ? DEFAULT_ZOOM : Math.clamp(zoomPercent, MIN_ZOOM, MAX_ZOOM));
    language.subscribe((previous, changed) -> remember(state -> state.withLanguage(changed)));
    colourMode.subscribe((previous, changed) -> remember(state -> state.withColourMode(changed)));
    zoom.subscribe((previous, changed) -> remember(state -> state.withZoom(changed.intValue())));
    this.quit = quit;
    overlayShortcut =
        new Shortcut(List.of("F1", "?"), "shell.help", () -> overlayVisible.set(true));
    globalShortcuts =
        List.of(
            overlayShortcut,
            new Shortcut(List.of("Ctrl+L"), "shortcut.toggleLanguage", this::toggleLanguage),
            new Shortcut(List.of("Ctrl+D"), "shortcut.toggleColourMode", this::toggleColourMode),
            new Shortcut(List.of(SETTINGS_KEY), "shortcut.settings", this::openSettings),
            new Shortcut(List.of("Ctrl+Q"), "shortcut.quit", this::quit));
  }

  public ReadOnlyObjectProperty<Language> languageProperty() {
    return language.getReadOnlyProperty();
  }

  public ReadOnlyObjectProperty<ColourMode> colourModeProperty() {
    return colourMode.getReadOnlyProperty();
  }

  public ReadOnlyObjectProperty<Screen> screenProperty() {
    return screen.getReadOnlyProperty();
  }

  public ObservableBooleanValue backVisible() {
    return screen.isNotEqualTo(Screen.HOME);
  }

  public ObservableStringValue appName() {
    return text("app.name");
  }

  public ObservableStringValue screenTitle() {
    return Bindings.createStringBinding(
        () -> bundle().getString(titleKeys.getOrDefault(screen.get(), screen.get().titleKey())),
        language,
        screen,
        titleKeys);
  }

  public ObservableBooleanValue settingsVisible() {
    return screen.isNotEqualTo(Screen.SETTINGS);
  }

  public ObservableStringValue settingsText() {
    return Bindings.createStringBinding(() -> format("shell.settings", SETTINGS_KEY), language);
  }

  public void openSettings() {
    open(Screen.SETTINGS);
  }

  public ObservableStringValue backText() {
    return text("shell.back");
  }

  public ObservableStringValue helpText() {
    return text("shell.help");
  }

  public ObservableStringValue lightModeText() {
    return text("shell.lightMode");
  }

  public ObservableStringValue darkModeText() {
    return text("shell.darkMode");
  }

  public ObservableStringValue polishText() {
    return text("shell.polish");
  }

  public ObservableStringValue englishText() {
    return text("shell.english");
  }

  public void selectLanguage(Language selected) {
    language.set(selected);
  }

  public void toggleLanguage() {
    language.set(language.get().other());
  }

  public void selectColourMode(ColourMode selected) {
    colourMode.set(selected);
  }

  public void toggleColourMode() {
    colourMode.set(colourMode.get() == ColourMode.LIGHT ? ColourMode.DARK : ColourMode.LIGHT);
  }

  public ObservableDoubleValue zoomScale() {
    return zoom.divide(100.0);
  }

  public ObservableStringValue zoomText() {
    return Bindings.createStringBinding(
        () -> format("shell.zoomLevel", zoom.get()), language, zoom);
  }

  public ObservableBooleanValue zoomVisible() {
    return screen.isEqualTo(Screen.ROUND);
  }

  public ObservableBooleanValue zoomInDisabled() {
    return zoom.greaterThanOrEqualTo(MAX_ZOOM);
  }

  public ObservableBooleanValue zoomOutDisabled() {
    return zoom.lessThanOrEqualTo(MIN_ZOOM);
  }

  public ObservableStringValue zoomInText() {
    return text("shell.zoomIn");
  }

  public ObservableStringValue zoomOutText() {
    return text("shell.zoomOut");
  }

  public void zoomIn() {
    zoom.set(Math.min(MAX_ZOOM, zoom.get() + ZOOM_STEP));
  }

  public void zoomOut() {
    zoom.set(Math.max(MIN_ZOOM, zoom.get() - ZOOM_STEP));
  }

  public void open(Screen next) {
    if (next == screen.get()) {
      return;
    }
    if (next == Screen.HOME || history.contains(next)) {
      dropHistoryDownTo(next);
    } else {
      history.push(screen.get());
    }
    screen.set(next);
  }

  private void dropHistoryDownTo(Screen reopened) {
    Screen dropped = null;
    while (!history.isEmpty() && dropped != reopened) {
      dropped = history.pop();
    }
  }

  public @Nullable WindowPlacement window() {
    return stored.get().window();
  }

  public void rememberWindow(WindowPlacement placement) {
    remember(state -> state.withWindow(placement));
  }

  ObservableValue<StoredState> stored() {
    return stored.getReadOnlyProperty();
  }

  void rememberSession(Session session) {
    remember(state -> state.withSession(session));
  }

  void rememberTranslationTarget(Language target) {
    remember(state -> state.withTranslationTarget(target));
  }

  private void remember(UnaryOperator<StoredState> change) {
    StoredState changed = change.apply(stored.get());
    if (!changed.equals(stored.get())) {
      stored.set(changed);
      store.save(changed);
    }
  }

  public void quit() {
    quit.run();
  }

  public void back() {
    backActions.getOrDefault(screen.get(), this::previous).run();
  }

  void previous() {
    screen.set(history.isEmpty() ? Screen.HOME : history.pop());
  }

  void declareBack(Screen declaring, Runnable action) {
    backActions.put(declaring, action);
  }

  void declareTitle(Screen titled, String titleKey) {
    titleKeys.put(titled, titleKey);
  }

  public ObservableBooleanValue overlayVisible() {
    return overlayVisible.getReadOnlyProperty();
  }

  public String overlayKey() {
    return overlayShortcut.keys().getFirst();
  }

  public ObservableValue<List<ShortcutHint>> overlayHints() {
    return Bindings.createObjectBinding(
        () ->
            activeShortcuts()
                .map(shortcut ->
                    new ShortcutHint(shortcut.keys(), bundle().getString(shortcut.labelKey())))
                .toList(),
        language,
        screen,
        screenShortcuts);
  }

  public void openOverlay() {
    overlayVisible.set(true);
  }

  public void closeOverlay() {
    overlayVisible.set(false);
  }

  public void declareShortcuts(Screen declaring, List<Shortcut> shortcuts) {
    screenShortcuts.put(declaring, List.copyOf(shortcuts));
  }

  public boolean press(String keys, boolean typingInTextField) {
    if (overlayVisible.get()) {
      if (keys.equals("Esc") || overlayShortcut.matches(keys)) {
        closeOverlay();
      } else {
        globalShortcuts.stream()
            .filter(shortcut -> shortcut.matches(keys))
            .findFirst()
            .ifPresent(shortcut -> shortcut.action().accept(keys));
      }
      return true;
    }
    boolean typed = typingInTextField && plain(keys);
    Optional<Shortcut> match =
        activeShortcuts()
            .filter(shortcut -> !typed || shortcut.whileTyping())
            .filter(shortcut -> shortcut.matches(keys))
            .findFirst();
    match.ifPresent(shortcut -> shortcut.action().accept(keys));
    return match.isPresent();
  }

  private Stream<Shortcut> activeShortcuts() {
    return Stream.concat(
        globalShortcuts.stream(), screenShortcuts.getOrDefault(screen.get(), List.of()).stream());
  }

  private static boolean plain(String keys) {
    if (keys.contains("Ctrl+") || keys.contains("Alt+")) {
      return false;
    }
    String key = keys.substring(keys.lastIndexOf('+') + 1);
    return key.length() <= 1 || key.equals("Space");
  }

  private ResourceBundle bundle() {
    return ResourceBundle.getBundle(
        BUNDLE,
        language.get().locale(),
        ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
  }

  ObservableStringValue text(String key) {
    return Bindings.createStringBinding(() -> bundle().getString(key), language);
  }

  String format(String key, Object... arguments) {
    return MessageFormat.format(bundle().getString(key), arguments);
  }

  String providerName(ModelConfig.Provider provider) {
    return format(
        switch (provider) {
          case OLLAMA -> "ai.provider.ollama";
          case ANTHROPIC -> "ai.provider.anthropic";
          case OPENAI_COMPATIBLE -> "ai.provider.openAiCompatible";
          case NONE, MOCK -> "ai.provider.model";
        });
  }

  String count(String key, int count, Object... more) {
    Object[] arguments = new Object[more.length + 1];
    arguments[0] = count;
    System.arraycopy(more, 0, arguments, 1, more.length);
    return format(key + "." + language.get().pluralForm(count), arguments);
  }

  String cause(ModelException failure) {
    return failure
        .reason()
        .flatMap(reason -> failure.connection().map(connection -> translated(reason, connection)))
        .orElseGet(failure::detail);
  }

  private String translated(ModelException.Reason reason, ModelConfig connection) {
    String key =
        switch (reason) {
          case NOT_REACHABLE -> "ai.cause.notReachable";
          case KEY_REJECTED -> "ai.cause.keyRejected";
          case NO_SUCH_MODEL -> "ai.cause.noSuchModel";
          case TIMED_OUT -> "ai.cause.timedOut";
        };
    return format(
        key,
        providerName(connection.provider()),
        connection.address(),
        connection.name(),
        String.valueOf(connection.timeout().toSeconds()));
  }
}
