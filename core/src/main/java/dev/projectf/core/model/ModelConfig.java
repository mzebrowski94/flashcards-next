package dev.projectf.core.model;

public record ModelConfig(Provider provider, String endpoint, String name) {

  public enum Provider {
    NONE,
    MOCK
  }
}
