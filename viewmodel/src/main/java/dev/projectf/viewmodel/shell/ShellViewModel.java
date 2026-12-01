package dev.projectf.viewmodel.shell;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.ResourceBundle;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.value.ObservableBooleanValue;
import javafx.beans.value.ObservableStringValue;

public final class ShellViewModel {

  private static final String BUNDLE = "dev.projectf.viewmodel.messages";

  private final ReadOnlyObjectWrapper<Language> language = new ReadOnlyObjectWrapper<>();
  private final ReadOnlyObjectWrapper<ColourMode> colourMode = new ReadOnlyObjectWrapper<>();
  private final ReadOnlyObjectWrapper<Screen> screen = new ReadOnlyObjectWrapper<>(Screen.HOME);
  private final Deque<Screen> history = new ArrayDeque<>();

  public ShellViewModel(Locale systemLocale, SystemColourScheme systemColourScheme) {
    language.set(Language.of(systemLocale));
    colourMode.set(systemColourScheme.colourMode());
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
        () -> bundle().getString(screen.get().titleKey()), language, screen);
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
    language.set(language.get() == Language.POLISH ? Language.ENGLISH : Language.POLISH);
  }

  public void selectColourMode(ColourMode selected) {
    colourMode.set(selected);
  }

  public void toggleColourMode() {
    colourMode.set(colourMode.get() == ColourMode.LIGHT ? ColourMode.DARK : ColourMode.LIGHT);
  }

  public void open(Screen next) {
    if (next == screen.get()) {
      return;
    }
    if (next == Screen.HOME) {
      history.clear();
    } else {
      history.push(screen.get());
    }
    screen.set(next);
  }

  public void back() {
    screen.set(history.isEmpty() ? Screen.HOME : history.pop());
  }

  private ResourceBundle bundle() {
    return ResourceBundle.getBundle(
        BUNDLE,
        language.get().locale(),
        ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES));
  }

  private ObservableStringValue text(String key) {
    return Bindings.createStringBinding(() -> bundle().getString(key), language);
  }
}
