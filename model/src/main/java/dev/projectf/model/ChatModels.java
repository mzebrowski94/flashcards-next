package dev.projectf.model;

import dev.langchain4j.model.anthropic.AnthropicChatModel;
import dev.langchain4j.model.anthropic.AnthropicModelCatalog;
import dev.langchain4j.model.catalog.ModelCatalog;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.model.openai.OpenAiModelCatalog;
import dev.projectf.core.model.ModelConfig;
import org.jspecify.annotations.Nullable;

final class ChatModels {

  private ChatModels() {}

  static ChatModel ollama(ModelConfig config) {
    return openAi(config).reasoningEffort("none").build();
  }

  static ChatModel openAiCompatible(ModelConfig config, @Nullable String key) {
    return openAi(config).apiKey(key).build();
  }

  static ChatModel anthropic(ModelConfig config, String key) {
    return AnthropicChatModel.builder()
        .baseUrl(config.address())
        .apiKey(key)
        .modelName(config.name())
        .timeout(config.timeout())
        .maxRetries(0)
        .build();
  }

  static ModelCatalog openAiCatalog(ModelConfig config, @Nullable String key) {
    return OpenAiModelCatalog.builder()
        .baseUrl(config.address())
        .apiKey(key)
        .connectTimeout(config.timeout())
        .readTimeout(config.timeout())
        .build();
  }

  static ModelCatalog anthropicCatalog(ModelConfig config, String key) {
    return AnthropicModelCatalog.builder()
        .baseUrl(config.address())
        .apiKey(key)
        .timeout(config.timeout())
        .build();
  }

  private static OpenAiChatModel.OpenAiChatModelBuilder openAi(ModelConfig config) {
    return OpenAiChatModel.builder()
        .baseUrl(config.address())
        .modelName(config.name())
        .timeout(config.timeout())
        .maxRetries(0);
  }
}
