package dev.projectf.viewmodel.shell;

import java.util.List;

public record ShortcutHint(List<String> keys, String label) {

  public ShortcutHint {
    keys = List.copyOf(keys);
  }
}
