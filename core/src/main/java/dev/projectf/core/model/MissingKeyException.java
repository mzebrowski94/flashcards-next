package dev.projectf.core.model;

public final class MissingKeyException extends Exception {

  private static final long serialVersionUID = 1L;

  private final ModelConfig.Provider provider;

  public MissingKeyException(ModelConfig.Provider provider) {
    super("No key stored and " + provider.keyVariable() + " is not set");
    this.provider = provider;
  }

  public ModelConfig.Provider provider() {
    return provider;
  }
}
