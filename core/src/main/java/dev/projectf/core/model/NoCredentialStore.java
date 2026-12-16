package dev.projectf.core.model;

import java.io.IOException;
import java.util.Optional;

final class NoCredentialStore implements CredentialStore {

  private static final String NOT_AVAILABLE = "No credential store on this system.";

  @Override
  public boolean available() {
    return false;
  }

  @Override
  public Optional<String> read(ModelConfig.Provider provider) {
    return Optional.empty();
  }

  @Override
  public void save(ModelConfig.Provider provider, String key) throws IOException {
    throw new IOException(NOT_AVAILABLE);
  }

  @Override
  public void delete(ModelConfig.Provider provider) throws IOException {
    throw new IOException(NOT_AVAILABLE);
  }
}
