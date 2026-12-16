package dev.projectf.model;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.projectf.core.model.ModelConfig;

final class ChatModels {

  private ChatModels() {}

  static ChatModel ollama(ModelConfig config) {
    return openAi(config).reasoningEffort("none").build();
  }

  static ChatModel openAiCompatible(ModelConfig config) {
    return openAi(config).build();
  }

  private static OpenAiChatModel.OpenAiChatModelBuilder openAi(ModelConfig config) {
    return OpenAiChatModel.builder()
        .baseUrl(config.address())
        .modelName(config.name())
        .timeout(config.timeout())
        .maxRetries(0);
  }
}
