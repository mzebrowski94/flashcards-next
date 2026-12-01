package dev.projectf.viewmodel.shell;

import org.jspecify.annotations.Nullable;

public record StoredState(
    @Nullable Language language,
    @Nullable ColourMode colourMode,
    @Nullable WindowPlacement window,
    @Nullable Session session,
    @Nullable Integer zoomPercent) {

  public static final StoredState NONE = new StoredState(null, null, null, null, null);

  public StoredState withLanguage(Language changed) {
    return new StoredState(changed, colourMode, window, session, zoomPercent);
  }

  public StoredState withColourMode(ColourMode changed) {
    return new StoredState(language, changed, window, session, zoomPercent);
  }

  public StoredState withWindow(WindowPlacement changed) {
    return new StoredState(language, colourMode, changed, session, zoomPercent);
  }

  public StoredState withSession(Session changed) {
    return new StoredState(language, colourMode, window, changed, zoomPercent);
  }

  public StoredState withZoom(int changed) {
    return new StoredState(language, colourMode, window, session, changed);
  }
}
