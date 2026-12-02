package dev.projectf.viewmodel.shell;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public record Shortcut(
    List<String> keys, String labelKey, Consumer<String> action, BooleanSupplier active) {

  public Shortcut {
    keys = List.copyOf(keys);
  }

  public Shortcut(List<String> keys, String labelKey, Consumer<String> action) {
    this(keys, labelKey, action, () -> true);
  }

  public Shortcut(List<String> keys, String labelKey, Runnable action) {
    this(keys, labelKey, pressed -> action.run());
  }

  boolean matches(String pressed) {
    return keys.contains(pressed) && active.getAsBoolean();
  }
}
