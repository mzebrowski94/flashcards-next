package dev.projectf.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Constructor;
import java.lang.reflect.RecordComponent;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Objects;
import java.util.Properties;
import java.util.SequencedMap;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

public final class ConfigBinder {

  private static final String SUFFIX = "Config";
  private static final Pattern WHOLE_SECONDS = Pattern.compile("[0-9]{1,18}s");

  private ConfigBinder() {}

  public static <R extends Record> R bind(Class<R> type, Properties overrides)
      throws ConfigException {
    return bind(type, overrides, defaults(type));
  }

  public static <R extends Record> R bind(Class<R> type, Properties overrides, Properties defaults)
      throws ConfigException {
    String prefix = prefix(type);
    RecordComponent[] components = Objects.requireNonNull(type.getRecordComponents());
    Set<String> keys =
        Arrays.stream(components)
            .map(component -> prefix + "." + component.getName())
            .collect(Collectors.toCollection(TreeSet::new));
    for (String key : defaults.stringPropertyNames()) {
      if (!keys.contains(key)) {
        throw new ConfigException(
            "The defaults of " + type.getSimpleName() + " have the unknown key " + key);
      }
    }
    for (String key : overrides.stringPropertyNames()) {
      if (!keys.contains(key)) {
        throw new ConfigException(
            "Unknown key " + key + "; the keys are " + String.join(", ", keys));
      }
    }
    Object[] values = new Object[components.length];
    Class<?>[] types = new Class<?>[components.length];
    for (int index = 0; index < components.length; index++) {
      String key = prefix + "." + components[index].getName();
      String fallback = defaults.getProperty(key);
      if (fallback == null) {
        throw new ConfigException(
            "The defaults of " + type.getSimpleName() + " have no key " + key);
      }
      String text = overrides.getProperty(key, fallback);
      types[index] = components[index].getType();
      values[index] = value(types[index], key, text);
    }
    try {
      Constructor<R> constructor = type.getDeclaredConstructor(types);
      return constructor.newInstance(values);
    } catch (ReflectiveOperationException e) {
      throw new ConfigException("Cannot create " + type.getSimpleName() + ": " + e);
    }
  }

  public static SequencedMap<String, String> properties(Record config) throws ConfigException {
    Class<?> type = config.getClass();
    String prefix = prefix(type);
    SequencedMap<String, String> lines = new LinkedHashMap<>();
    for (RecordComponent component : Objects.requireNonNull(type.getRecordComponents())) {
      String key = prefix + "." + component.getName();
      Object value;
      try {
        value = component.getAccessor().invoke(config);
      } catch (ReflectiveOperationException e) {
        throw new ConfigException(
            "Cannot read " + key + " from " + type.getSimpleName() + ": " + e);
      }
      lines.put(key, text(key, value));
    }
    return lines;
  }

  private static String prefix(Class<?> type) throws ConfigException {
    String name = type.getSimpleName();
    if (!name.endsWith(SUFFIX) || name.length() == SUFFIX.length()) {
      throw new ConfigException(name + " is not named <Name>" + SUFFIX);
    }
    String stem = name.substring(0, name.length() - SUFFIX.length());
    return stem.substring(0, 1).toLowerCase(Locale.ROOT) + stem.substring(1);
  }

  private static String spelling(Enum<?> constant) {
    return constant.name().toLowerCase(Locale.ROOT).replace('_', '-');
  }

  private static Object value(Class<?> type, String key, String text) throws ConfigException {
    if (type == String.class) {
      return text;
    }
    if (type == Duration.class) {
      return duration(key, text);
    }
    if (!type.isEnum()) {
      throw new ConfigException(
          key
              + " is a "
              + type.getSimpleName()
              + "; the binder reads only String, enums and Duration");
    }
    Object[] constants = Objects.requireNonNull(type.getEnumConstants());
    String wanted = text.strip().replace('-', '_');
    for (Object constant : constants) {
      if (((Enum<?>) constant).name().equalsIgnoreCase(wanted)) {
        return constant;
      }
    }
    throw new ConfigException(
        key
            + " is '"
            + text
            + "'; expected one of "
            + Arrays.stream(constants)
                .map(constant -> spelling((Enum<?>) constant))
                .collect(Collectors.joining(", ")));
  }

  private static String text(String key, @Nullable Object value) throws ConfigException {
    if (value instanceof String text) {
      return text;
    }
    if (value instanceof Enum<?> constant) {
      return spelling(constant);
    }
    if (value instanceof Duration duration) {
      if (duration.isPositive() && duration.toNanosPart() == 0) {
        return duration.toSeconds() + "s";
      }
      throw new ConfigException(
          key + " is " + duration + "; expected whole seconds above zero, such as 120s");
    }
    throw new ConfigException(
        key + " is " + value + "; the binder writes only String, enums and Duration");
  }

  private static Duration duration(String key, String text) throws ConfigException {
    String value = text.strip();
    if (WHOLE_SECONDS.matcher(value).matches()) {
      long seconds = Long.parseLong(value.substring(0, value.length() - 1));
      if (seconds > 0) {
        return Duration.ofSeconds(seconds);
      }
    }
    throw new ConfigException(
        key + " is '" + text + "'; expected whole seconds above zero, such as 120s");
  }

  private static Properties defaults(Class<?> type) throws ConfigException {
    String name = type.getSimpleName() + ".properties";
    try (InputStream stream = type.getResourceAsStream(name)) {
      if (stream == null) {
        throw new ConfigException("No default file " + name + " beside " + type.getName());
      }
      Properties properties = new Properties();
      properties.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
      return properties;
    } catch (IOException e) {
      throw new ConfigException("Cannot read " + name + ": " + e.getMessage());
    }
  }
}
