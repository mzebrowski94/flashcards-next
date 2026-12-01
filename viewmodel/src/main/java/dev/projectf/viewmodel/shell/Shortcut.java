package dev.projectf.viewmodel.shell;

import java.util.List;

public record Shortcut(List<String> keys, String labelKey, Runnable action) {

  public Shortcut {
    keys = List.copyOf(keys);
  }

  boolean matches(String pressed) {
    return keys.contains(pressed);
  }
}
