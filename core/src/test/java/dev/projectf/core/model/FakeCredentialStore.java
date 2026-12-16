package dev.projectf.core.model;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public final class FakeCredentialStore implements CredentialStore {

  private final Map<ModelConfig.Provider, String> keys = new EnumMap<>(ModelConfig.Provider.class);

  @Override
  public boolean available() {
    return true;
  }

  @Override
  public Optional<String> read(ModelConfig.Provider provider) {
    return Optional.ofNullable(keys.get(provider));
  }

  @Override
  public void save(ModelConfig.Provider provider, String key) {
    keys.put(provider, key);
  }

  @Override
  public void delete(ModelConfig.Provider provider) {
    keys.remove(provider);
  }
}
