package dev.projectf.ui.fx;

import dev.projectf.viewmodel.shell.ColourMode;
import dev.projectf.viewmodel.shell.SystemColourScheme;
import javafx.application.ColorScheme;
import javafx.application.Platform;

public final class FxSystemColourScheme implements SystemColourScheme {

  @Override
  public ColourMode colourMode() {
    return Platform.getPreferences().getColorScheme() == ColorScheme.DARK
        ? ColourMode.DARK
        : ColourMode.LIGHT;
  }
}
