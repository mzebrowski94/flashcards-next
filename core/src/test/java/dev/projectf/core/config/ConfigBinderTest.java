package dev.projectf.core.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;

final class ConfigBinderTest {

  private static final Properties DEFAULTS =
      properties(Map.of("sample.colour", "red", "sample.label", "plain"));
  private static final Properties WAIT_DEFAULTS = properties(Map.of("wait.timeout", "60s"));

  @Test
  void anOverrideReplacesItsDefaultAndIgnoresTheCaseOfAnEnum() throws ConfigException {
    assertThat(
            ConfigBinder.bind(
                SampleConfig.class, properties(Map.of("sample.colour", "Blue")), DEFAULTS))
        .isEqualTo(new SampleConfig(Colour.BLUE, "plain"));
  }

  @Test
  void anEnumReadsHyphensAndUnderscoresAlikeInAnyCase() throws ConfigException {
    List<Colour> colours = new ArrayList<>();
    for (String text : List.of("dark-blue", "DARK_BLUE", "Dark_Blue", "dARK-bLUE")) {
      colours.add(
          ConfigBinder.bind(SampleConfig.class, properties(Map.of("sample.colour", text)), DEFAULTS)
              .colour());
    }

    assertThat(colours)
        .extracting(Colour::name)
        .containsExactly("DARK_BLUE", "DARK_BLUE", "DARK_BLUE", "DARK_BLUE");
  }

  @Test
  void aDurationIsWholeSecondsFollowedByS() throws ConfigException {
    assertThat(
            ConfigBinder.bind(
                    WaitConfig.class, properties(Map.of("wait.timeout", "120s")), WAIT_DEFAULTS)
                .timeout())
        .isEqualTo(Duration.ofMinutes(2));
  }

  @Test
  void aDurationOfZeroWithoutAUnitOrInMinutesIsRefused() {
    List<String> problems = new ArrayList<>();
    for (String text : List.of("0s", "120", "2m")) {
      try {
        ConfigBinder.bind(
            WaitConfig.class, properties(Map.of("wait.timeout", text)), WAIT_DEFAULTS);
      } catch (ConfigException e) {
        problems.add(e.getMessage());
      }
    }

    assertThat(problems)
        .extracting(problem -> problem)
        .containsExactly(
            "wait.timeout is '0s'; expected whole seconds above zero, such as 120s",
            "wait.timeout is '120'; expected whole seconds above zero, such as 120s",
            "wait.timeout is '2m'; expected whole seconds above zero, such as 120s");
  }

  @Test
  void theInverseWritesEveryComponentAsTheFileSpellsIt() throws ConfigException {
    assertThat(ConfigBinder.properties(new SampleConfig(Colour.DARK_BLUE, "")).entrySet())
        .extracting(line -> line.getKey() + "=" + line.getValue())
        .containsExactly("sample.colour=dark-blue", "sample.label=");
  }

  @Test
  void aHyphenatedEnumAndAnUntrimmedTextBindBackToTheSameRecord() throws ConfigException {
    SampleConfig config = new SampleConfig(Colour.DARK_BLUE, " two  words ");
    Properties written = new Properties();
    written.putAll(ConfigBinder.properties(config));

    assertThat(ConfigBinder.bind(SampleConfig.class, written, DEFAULTS)).isEqualTo(config);
  }

  @Test
  void theInverseRefusesADurationThatIsNotWholeSeconds() {
    assertThatThrownBy(() -> ConfigBinder.properties(new WaitConfig(Duration.ofMillis(1500))))
        .isInstanceOf(ConfigException.class)
        .hasMessage("wait.timeout is PT1.5S; expected whole seconds above zero, such as 120s");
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
        .hasMessage("sample.colour is 'green'; expected one of red, blue, dark-blue");
  }

  @Test
  void aComponentOfAnotherTypeFailsAndNamesIt() {
    assertThatThrownBy(() ->
            ConfigBinder.bind(
                CountConfig.class, new Properties(), properties(Map.of("count.count", "3"))))
        .isInstanceOf(ConfigException.class)
        .hasMessage("count.count is a int; the binder reads only String, enums and Duration");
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
    BLUE,
    DARK_BLUE
  }

  record SampleConfig(Colour colour, String label) {}

  record CountConfig(int count) {}

  record WaitConfig(Duration timeout) {}
}
