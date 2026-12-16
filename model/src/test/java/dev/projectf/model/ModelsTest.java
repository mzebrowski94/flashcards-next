package dev.projectf.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.projectf.core.config.ConfigBinder;
import dev.projectf.core.config.ConfigException;
import dev.projectf.core.model.FakeCredentialStore;
import dev.projectf.core.model.MissingKeyException;
import dev.projectf.core.model.ModelConfig;
import java.time.Duration;
import java.util.Properties;
import org.junit.jupiter.api.Test;

final class ModelsTest {

  private final Models models = new Models(new FakeCredentialStore(), name -> null);

  @Test
  void theDefaultsConnectNoModel() throws ConfigException, MissingKeyException {
    assertThat(models.of(ConfigBinder.bind(ModelConfig.class, new Properties())).connected())
        .isFalse();
  }

  @Test
  void theMockProviderConnectsTheMockModel() throws ConfigException, MissingKeyException {
    Properties overrides = new Properties();
    overrides.setProperty("model.provider", "mock");

    assertThat(models.of(ConfigBinder.bind(ModelConfig.class, overrides)).connected()).isTrue();
  }

  @Test
  void anthropicWithNoStoredKeyAndNoVariableIsAMissingKey() {
    ModelConfig anthropic =
        new ModelConfig(
            ModelConfig.Provider.ANTHROPIC, "", "claude-haiku-5-5", Duration.ofMinutes(2));

    assertThatThrownBy(() -> models.of(anthropic))
        .isInstanceOf(MissingKeyException.class)
        .hasMessage("No key stored and FLASHCARDS_ANTHROPIC_API_KEY is not set");
  }
}
