package dev.projectf.core.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

final class ConfigBinderTest {

  private static final Properties DEFAULTS =
      properties(Map.of("sample.colour", "red", "sample.label", "plain"));

  @Test
  void anOverrideReplacesItsDefaultAndIgnoresTheCaseOfAnEnum() throws ConfigException {
    assertThat(
            ConfigBinder.bind(
                SampleConfig.class, properties(Map.of("sample.colour", "Blue")), DEFAULTS))
        .isEqualTo(new SampleConfig(Colour.BLUE, "plain"));
  }

  @Test
  void noOverridesGiveTheDefaults() throws ConfigException {
    assertThat(ConfigBinder.bind(SampleConfig.class, new Properties(), DEFAULTS))
        .isEqualTo(new SampleConfig(Colour.RED, "plain"));
  }

  @Test
  void anUnknownOverrideKeyFailsAndNamesTheKnownKeys() {
    assertThatThrownBy(() ->
            ConfigBinder.bind(
                SampleConfig.class, properties(Map.of("sample.colur", "blue")), DEFAULTS))
        .isInstanceOf(ConfigException.class)
        .hasMessage("Unknown key sample.colur; the keys are sample.colour, sample.label");
  }

  @Test
  void aKeyMissingFromTheDefaultsFails() {
    assertThatThrownBy(() ->
            ConfigBinder.bind(
                SampleConfig.class,
                properties(Map.of("sample.label", "set")),
                properties(Map.of("sample.colour", "red"))))
        .isInstanceOf(ConfigException.class)
        .hasMessage("The defaults of SampleConfig have no key sample.label");
  }

  @Test
  void anUnknownKeyInTheDefaultsFails() {
    Properties defaults = properties(Map.of("sample.size", "large"));
    defaults.putAll(DEFAULTS);

    assertThatThrownBy(() -> ConfigBinder.bind(SampleConfig.class, new Properties(), defaults))
        .isInstanceOf(ConfigException.class)
        .hasMessage("The defaults of SampleConfig have the unknown key sample.size");
  }

  @Test
  void aValueOutsideTheEnumNamesTheChoices() {
    assertThatThrownBy(() ->
            ConfigBinder.bind(
                SampleConfig.class, properties(Map.of("sample.colour", "green")), DEFAULTS))
        .isInstanceOf(ConfigException.class)
        .hasMessage("sample.colour is 'green'; expected one of red, blue");
  }

  @Test
  void aComponentOfAnotherTypeFailsAndNamesIt() {
    assertThatThrownBy(() ->
            ConfigBinder.bind(
                CountConfig.class, new Properties(), properties(Map.of("count.count", "3"))))
        .isInstanceOf(ConfigException.class)
        .hasMessage("count.count is a int; the binder reads only String and enums");
  }

  @Test
  void aRecordWithoutADefaultFileFails() {
    assertThatThrownBy(() -> ConfigBinder.bind(SampleConfig.class, new Properties()))
        .isInstanceOf(ConfigException.class)
        .hasMessage(
            "No default file SampleConfig.properties beside " + SampleConfig.class.getName());
  }

  private static Properties properties(Map<String, String> entries) {
    Properties properties = new Properties();
    properties.putAll(entries);
    return properties;
  }

  enum Colour {
    RED,
    BLUE
  }

  record SampleConfig(Colour colour, String label) {}

  record CountConfig(int count) {}
}
