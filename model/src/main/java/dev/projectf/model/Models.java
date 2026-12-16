package dev.projectf.model;

import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;

public final class Models {

  private Models() {}

  public static Model of(ModelConfig config) {
    return switch (config.provider()) {
      case NONE -> Model.none();
      case MOCK -> Model.mock();
    };
  }
}
