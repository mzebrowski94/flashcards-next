package dev.projectf.core.model;

import java.io.IOException;
import java.util.Optional;

/// Where the system keeps the API key of each Provider, apart from the configuration file.
public interface CredentialStore {

  /// The store of a system the app keeps no key on: not available, and it holds no key.
  static CredentialStore none() {
    return new NoCredentialStore();
  }

  /// Whether the system can keep a key; when not, only the environment variable gives one.
  boolean available();

  /// The Provider's stored key, empty when none is stored or the store cannot be read.
  Optional<String> read(ModelConfig.Provider provider);

  /// Stores the Provider's key, replacing the one stored before.
  ///
  /// @param provider the Provider the key belongs to
  /// @param key the API key
  /// @throws IOException when the store does not take the key
  void save(ModelConfig.Provider provider, String key) throws IOException;

  /// Removes the Provider's stored key, if there is one.
  ///
  /// @param provider the Provider whose key goes
  /// @throws IOException when the store does not remove the key
  void delete(ModelConfig.Provider provider) throws IOException;
}
