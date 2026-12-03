package dev.projectf.viewmodel.shell;

public enum AiAction {
  ASK("1", "ai.ask"),
  TRANSLATE("2", "ai.translate"),
  MNEMONIC("3", "ai.mnemonic"),
  CONDENSE("4", "ai.condense"),
  VOICE_ANSWER("5", "ai.voiceAnswer");

  private final String key;
  private final String labelKey;

  AiAction(String key, String labelKey) {
    this.key = key;
    this.labelKey = labelKey;
  }

  public String key() {
    return key;
  }

  String labelKey() {
    return labelKey;
  }

  String failedKey() {
    return labelKey + ".failed";
  }
}
