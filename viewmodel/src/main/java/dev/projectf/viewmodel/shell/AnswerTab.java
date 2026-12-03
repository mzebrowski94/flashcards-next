package dev.projectf.viewmodel.shell;

import java.util.Optional;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;

public enum AnswerTab {
  ANSWER("ai.tab.answer", null),
  CONDENSED("ai.tab.condensed", AiAction.CONDENSE),
  TRANSLATION("ai.tab.translation", AiAction.TRANSLATE);

  private final String labelKey;
  private final @Nullable AiAction action;

  AnswerTab(String labelKey, @Nullable AiAction action) {
    this.labelKey = labelKey;
    this.action = action;
  }

  static Optional<AnswerTab> of(AiAction action) {
    return Stream.of(values()).filter(tab -> tab.action == action).findFirst();
  }

  Optional<AiAction> action() {
    return Optional.ofNullable(action);
  }

  String labelKey() {
    return labelKey;
  }
}
