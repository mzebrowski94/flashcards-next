package dev.projectf.ui;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_BYTE;
import static java.lang.foreign.ValueLayout.JAVA_INT;

import dev.projectf.core.model.CredentialStore;
import dev.projectf.core.model.ModelConfig;
import java.io.IOException;
import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandleProxies;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Optional;

@SuppressWarnings("restricted")
final class WindowsCredentialStore implements CredentialStore {

  static final String PREFIX = "Flashcards/";

  private static final int CRED_TYPE_GENERIC = 1;
  private static final int CRED_PERSIST_LOCAL_MACHINE = 2;
  private static final int ERROR_NOT_FOUND = 1168;

  private static final StructLayout CREDENTIAL =
      MemoryLayout.structLayout(
          JAVA_INT.withName("Flags"),
          JAVA_INT.withName("Type"),
          ADDRESS.withName("TargetName"),
          ADDRESS.withName("Comment"),
          JAVA_INT.withName("LastWrittenLow"),
          JAVA_INT.withName("LastWrittenHigh"),
          JAVA_INT.withName("CredentialBlobSize"),
          MemoryLayout.paddingLayout(4),
          ADDRESS.withName("CredentialBlob"),
          JAVA_INT.withName("Persist"),
          JAVA_INT.withName("AttributeCount"),
          ADDRESS.withName("Attributes"),
          ADDRESS.withName("TargetAlias"),
          ADDRESS.withName("UserName"));

  private static final StructLayout CALL_STATE = Linker.Option.captureStateLayout();
  private static final long LAST_ERROR =
      CALL_STATE.byteOffset(MemoryLayout.PathElement.groupElement("GetLastError"));

  private final String prefix;
  private final CredWrite credWrite;
  private final CredRead credRead;
  private final CredDelete credDelete;
  private final CredFree credFree;

  private WindowsCredentialStore(String prefix, SymbolLookup advapi) {
    this.prefix = prefix;
    Linker linker = Linker.nativeLinker();
    Linker.Option lastError = Linker.Option.captureCallState("GetLastError");
    credWrite =
        MethodHandleProxies.asInterfaceInstance(
            CredWrite.class,
            linker.downcallHandle(
                advapi.findOrThrow("CredWriteW"),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT),
                lastError));
    credRead =
        MethodHandleProxies.asInterfaceInstance(
            CredRead.class,
            linker.downcallHandle(
                advapi.findOrThrow("CredReadW"),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT, ADDRESS),
                lastError));
    credDelete =
        MethodHandleProxies.asInterfaceInstance(
            CredDelete.class,
            linker.downcallHandle(
                advapi.findOrThrow("CredDeleteW"),
                FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT, JAVA_INT),
                lastError));
    credFree =
        MethodHandleProxies.asInterfaceInstance(
            CredFree.class,
            linker.downcallHandle(
                advapi.findOrThrow("CredFree"), FunctionDescriptor.ofVoid(ADDRESS)));
  }

  static CredentialStore forSystem(String osName) {
    if (!osName.toLowerCase(Locale.ROOT).startsWith("windows")) {
      return CredentialStore.none();
    }
    return open(PREFIX).orElseGet(CredentialStore::none);
  }

  static Optional<CredentialStore> open(String prefix) {
    try {
      return Optional.of(
          new WindowsCredentialStore(
              prefix, SymbolLookup.libraryLookup("Advapi32", Arena.global())));
    } catch (IllegalArgumentException | NoSuchElementException e) {
      return Optional.empty();
    }
  }

  @Override
  public boolean available() {
    return true;
  }

  @Override
  public Optional<String> read(ModelConfig.Provider provider) {
    try (Arena arena = Arena.ofConfined()) {
      MemorySegment found = arena.allocate(ADDRESS);
      if (credRead.call(
              arena.allocate(CALL_STATE), target(arena, provider), CRED_TYPE_GENERIC, 0, found)
          == 0) {
        return Optional.empty();
      }
      MemorySegment credential = found.get(ADDRESS, 0).reinterpret(CREDENTIAL.byteSize());
      try {
        int size = credential.get(JAVA_INT, offset("CredentialBlobSize"));
        byte[] blob =
            credential.get(ADDRESS, offset("CredentialBlob")).reinterpret(size).toArray(JAVA_BYTE);
        return Optional.of(new String(blob, StandardCharsets.UTF_16LE));
      } finally {
        credFree.call(credential);
      }
    }
  }

  @Override
  public void save(ModelConfig.Provider provider, String key) throws IOException {
    try (Arena arena = Arena.ofConfined()) {
      byte[] blob = key.getBytes(StandardCharsets.UTF_16LE);
      MemorySegment credential = arena.allocate(CREDENTIAL);
      credential.set(JAVA_INT, offset("Type"), CRED_TYPE_GENERIC);
      credential.set(ADDRESS, offset("TargetName"), target(arena, provider));
      credential.set(JAVA_INT, offset("CredentialBlobSize"), blob.length);
      credential.set(ADDRESS, offset("CredentialBlob"), arena.allocateFrom(JAVA_BYTE, blob));
      credential.set(JAVA_INT, offset("Persist"), CRED_PERSIST_LOCAL_MACHINE);
      MemorySegment state = arena.allocate(CALL_STATE);
      if (credWrite.call(state, credential, 0) == 0) {
        throw new IOException("Windows did not store the key: error " + lastError(state));
      }
    }
  }

  @Override
  public void delete(ModelConfig.Provider provider) throws IOException {
    try (Arena arena = Arena.ofConfined()) {
      MemorySegment state = arena.allocate(CALL_STATE);
      if (credDelete.call(state, target(arena, provider), CRED_TYPE_GENERIC, 0) == 0
          && lastError(state) != ERROR_NOT_FOUND) {
        throw new IOException("Windows did not remove the key: error " + lastError(state));
      }
    }
  }

  private MemorySegment target(Arena arena, ModelConfig.Provider provider) {
    String spelling = provider.name().toLowerCase(Locale.ROOT).replace('_', '-');
    return arena.allocateFrom(prefix + spelling, StandardCharsets.UTF_16LE);
  }

  private static long offset(String field) {
    return CREDENTIAL.byteOffset(MemoryLayout.PathElement.groupElement(field));
  }

  private static int lastError(MemorySegment state) {
    return state.get(JAVA_INT, LAST_ERROR);
  }

  public interface CredWrite {
    int call(MemorySegment state, MemorySegment credential, int flags);
  }

  public interface CredRead {
    int call(MemorySegment state, MemorySegment target, int type, int flags, MemorySegment found);
  }

  public interface CredDelete {
    int call(MemorySegment state, MemorySegment target, int type, int flags);
  }

  public interface CredFree {
    void call(MemorySegment buffer);
  }
}
