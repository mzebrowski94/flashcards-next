package dev.projectf.model;

import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;

public final class Models {

  private Models() {}

  public static Model of(ModelConfig config) {
    return switch (config.provider()) {
      case NONE, ANTHROPIC -> Model.none();
      case OLLAMA -> new ProviderModel(ChatModels.ollama(config), config);
      case OPENAI_COMPATIBLE -> new ProviderModel(ChatModels.openAiCompatible(config), config);
      case MOCK -> Model.mock();
    };
  }
}
