package dev.projectf.viewmodel.shell;

/// Keeps the StoredState between runs; a missing or unreadable store loads as StoredState.NONE.
public interface StateStore {

  StoredState load();

  void save(StoredState state);
}
