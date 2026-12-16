package dev.projectf.core.model;

import java.util.Optional;
import org.jspecify.annotations.Nullable;

public final class ModelException extends Exception {

  private static final long serialVersionUID = 1L;
  private static final int DETAIL_LENGTH = 200;

  private final @Nullable Reason reason;
  private final transient @Nullable ModelConfig connection;

  public ModelException(String detail) {
    super(oneLine(detail));
    reason = null;
    connection = null;
  }

  public ModelException(String detail, Reason reason, ModelConfig connection) {
    super(oneLine(detail));
    this.reason = reason;
    this.connection = connection;
  }

  public Optional<Reason> reason() {
    return Optional.ofNullable(reason);
  }

  public Optional<ModelConfig> connection() {
    return Optional.ofNullable(connection);
  }

  public String detail() {
    return String.valueOf(getMessage());
  }

  private static String oneLine(String detail) {
    String collapsed = detail.strip().replaceAll("\\s+", " ");
    return collapsed.length() <= DETAIL_LENGTH
        ? collapsed
        : collapsed.substring(0, DETAIL_LENGTH - 1).stripTrailing() + "…";
  }

  public enum Reason {
    NOT_REACHABLE,
    KEY_REJECTED,
    NO_SUCH_MODEL,
    TIMED_OUT
  }
}
