package dev.projectf.model;

import dev.langchain4j.model.anthropic.AnthropicChatModel;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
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

  private static OpenAiChatModel.OpenAiChatModelBuilder openAi(ModelConfig config) {
    return OpenAiChatModel.builder()
        .baseUrl(config.address())
        .modelName(config.name())
        .timeout(config.timeout())
        .maxRetries(0);
  }
}
