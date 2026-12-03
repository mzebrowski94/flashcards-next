package dev.projectf.core.model;

import static org.assertj.core.api.Assertions.assertThat;

import dev.projectf.core.config.ConfigBinder;
import dev.projectf.core.config.ConfigException;
import java.util.Properties;
import org.junit.jupiter.api.Test;

final class ModelConfigTest {

  @Test
  void theDefaultsConnectNoModel() throws ConfigException {
    assertThat(Model.of(ConfigBinder.bind(ModelConfig.class, new Properties())).connected())
        .isFalse();
  }

  @Test
  void theMockProviderConnectsTheMockModel() throws ConfigException {
    Properties overrides = new Properties();
    overrides.setProperty("model.provider", "mock");

    assertThat(Model.of(ConfigBinder.bind(ModelConfig.class, overrides)).connected()).isTrue();
  }
}
