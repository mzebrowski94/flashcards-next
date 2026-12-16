package dev.projectf.core.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.projectf.core.config.ConfigException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;

final class ModelConfigTest {

  @Test
  void aBlankModelNameIsRefusedForOllama() {
    assertThatThrownBy(() -> config(ModelConfig.Provider.OLLAMA, "", " ").check())
        .isInstanceOf(ConfigException.class)
        .hasMessage("model.name is blank; the Provider needs the name of a Model");
  }

  @Test
  void aBlankModelNameIsRefusedForAnthropic() {
    assertThatThrownBy(() -> config(ModelConfig.Provider.ANTHROPIC, "", "").check())
        .isInstanceOf(ConfigException.class)
        .hasMessage("model.name is blank; the Provider needs the name of a Model");
  }

  @Test
  void aBlankModelNameIsRefusedForOpenAiCompatible() {
    assertThatThrownBy(
            () -> config(ModelConfig.Provider.OPENAI_COMPATIBLE, "http://box:8080/v1", "").check())
        .isInstanceOf(ConfigException.class)
        .hasMessage("model.name is blank; the Provider needs the name of a Model");
  }

  @Test
  void aBlankAddressIsRefusedForOpenAiCompatible() {
    assertThatThrownBy(
            () -> config(ModelConfig.Provider.OPENAI_COMPATIBLE, " ", "qwen3.5:9b").check())
        .isInstanceOf(ConfigException.class)
        .hasMessage("model.endpoint is blank and the Provider has no default address");
  }

  @Test
  void aBlankAddressFollowsTheDefaultForOllamaAndAnthropic() {
    assertThatCode(
            () -> {
              config(ModelConfig.Provider.OLLAMA, "", "qwen3.5:9b").check();
              config(ModelConfig.Provider.ANTHROPIC, "", "claude-sonnet-5-5").check();
            })
        .doesNotThrowAnyException();
  }

  @Test
  void everyRefusedFieldIsNamedInFieldOrderAndOffRefusesNone() {
    assertThat(
            List.of(
                config(ModelConfig.Provider.OPENAI_COMPATIBLE, "", " "),
                config(ModelConfig.Provider.OLLAMA, "", ""),
                config(ModelConfig.Provider.NONE, "", "")))
        .extracting(ModelConfig::refusedKeys)
        .containsExactly(List.of("model.endpoint", "model.name"), List.of("model.name"), List.of());
  }

  @Test
  void openAiCompatibleWithAnAddressAndANameIsAccepted() {
    assertThatCode(() ->
            config(ModelConfig.Provider.OPENAI_COMPATIBLE, "http://box:8080/v1", "qwen").check())
        .doesNotThrowAnyException();
  }

  @Test
  void noneAndMockIgnoreABlankAddressAndName() {
    assertThatCode(
            () -> {
              config(ModelConfig.Provider.NONE, "", "").check();
              config(ModelConfig.Provider.MOCK, "", "").check();
            })
        .doesNotThrowAnyException();
  }

  private static ModelConfig config(ModelConfig.Provider provider, String endpoint, String name) {
    return new ModelConfig(provider, endpoint, name, Duration.ofMinutes(2));
  }
}
