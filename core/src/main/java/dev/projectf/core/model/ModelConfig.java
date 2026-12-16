package dev.projectf.core.model;

import dev.projectf.core.config.ConfigException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public record ModelConfig(Provider provider, String endpoint, String name, Duration timeout) {

  public static final String ENDPOINT_KEY = "model.endpoint";
  public static final String NAME_KEY = "model.name";

  public String address() {
    return endpoint.isBlank() ? provider.defaultEndpoint() : endpoint;
  }

  public List<String> refusedKeys() {
    if (provider == Provider.NONE || provider == Provider.MOCK) {
      return List.of();
    }
    List<String> refused = new ArrayList<>();
    if (address().isEmpty()) {
      refused.add(ENDPOINT_KEY);
    }
    if (name.isBlank()) {
      refused.add(NAME_KEY);
    }
    return List.copyOf(refused);
  }

  public void check() throws ConfigException {
    List<String> refused = refusedKeys();
    if (refused.contains(ENDPOINT_KEY)) {
      throw new ConfigException("model.endpoint is blank and the Provider has no default address");
    }
    if (refused.contains(NAME_KEY)) {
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
