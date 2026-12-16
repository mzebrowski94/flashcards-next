package dev.projectf.ui;

import static org.assertj.core.api.Assertions.assertThat;

import dev.projectf.core.model.CredentialStore;
import dev.projectf.core.model.ModelConfig;
import java.io.IOException;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;

final class WindowsCredentialStoreTest {

  @Test
  void anotherSystemHasNoStore() {
    assertThat(WindowsCredentialStore.forSystem("Linux").available()).isFalse();
  }

  @Test
  @EnabledOnOs(OS.WINDOWS)
  void windowsWritesReadsAndDeletesAKey() throws IOException {
    CredentialStore store =
        WindowsCredentialStore.open("Flashcards-test-" + UUID.randomUUID() + "/").orElseThrow();
    try {
      store.save(ModelConfig.Provider.ANTHROPIC, "sk-ant-test-ł1");
      store.save(ModelConfig.Provider.ANTHROPIC, "sk-ant-test-ł2");

      assertThat(store.available()).isTrue();
      assertThat(store.read(ModelConfig.Provider.ANTHROPIC)).contains("sk-ant-test-ł2");
      assertThat(store.read(ModelConfig.Provider.OPENAI_COMPATIBLE)).isEmpty();
    } finally {
      store.delete(ModelConfig.Provider.ANTHROPIC);
    }

    assertThat(store.read(ModelConfig.Provider.ANTHROPIC)).isEmpty();
  }

  @Test
  @EnabledOnOs(OS.WINDOWS)
  void deletingAMissingKeyIsNoFailure() throws IOException {
    CredentialStore store =
        WindowsCredentialStore.open("Flashcards-test-" + UUID.randomUUID() + "/").orElseThrow();

    store.delete(ModelConfig.Provider.ANTHROPIC);

    assertThat(store.read(ModelConfig.Provider.ANTHROPIC)).isEmpty();
  }
}
