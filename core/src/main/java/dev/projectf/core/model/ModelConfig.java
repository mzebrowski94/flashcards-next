package dev.projectf.core.model;

import dev.projectf.core.config.ConfigException;
import java.time.Duration;

public record ModelConfig(Provider provider, String endpoint, String name, Duration timeout) {

  public String address() {
    return endpoint.isBlank() ? provider.defaultEndpoint() : endpoint;
  }

  public void check() throws ConfigException {
    if (provider == Provider.NONE || provider == Provider.MOCK) {
      return;
    }
    if (address().isEmpty()) {
      throw new ConfigException("model.endpoint is blank and the Provider has no default address");
    }
    if (name.isBlank()) {
      throw new ConfigException("model.name is blank; the Provider needs the name of a Model");
    }
  }

  public enum Provider {
    NONE(""),
    MOCK(""),
    OLLAMA("http://localhost:11434/v1"),
    ANTHROPIC("https://api.anthropic.com/v1/"),
    OPENAI_COMPATIBLE("");

    private final String defaultEndpoint;

    Provider(String defaultEndpoint) {
      this.defaultEndpoint = defaultEndpoint;
    }

    public String defaultEndpoint() {
      return defaultEndpoint;
    }

    public String keyVariable() {
      return "FLASHCARDS_" + name() + "_API_KEY";
    }
  }
}
