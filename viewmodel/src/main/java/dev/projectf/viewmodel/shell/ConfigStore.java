package dev.projectf.viewmodel.shell;

import dev.projectf.core.config.ConfigException;

/// Writes a configuration record into the configuration file, so that the next start binds the same
/// record; a failure names the file and leaves it as it was.
public interface ConfigStore {

  void save(Record config) throws ConfigException;
}
