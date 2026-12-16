package dev.projectf.model;

import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.exception.AuthenticationException;
import dev.langchain4j.exception.HttpException;
import dev.langchain4j.exception.ModelNotFoundException;
import dev.langchain4j.exception.TimeoutException;
import dev.langchain4j.exception.UnresolvedModelServerException;
import dev.langchain4j.model.catalog.ModelDescription;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.input.PromptTemplate;
import dev.langchain4j.model.output.FinishReason;
import dev.projectf.core.library.Card;
import dev.projectf.core.model.FollowUp;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelCatalog;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import dev.projectf.core.model.ModelException.Reason;
import dev.projectf.core.model.Recording;
import dev.projectf.core.model.VoiceEvaluation;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.SocketException;
import java.net.UnknownHostException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

final class ProviderModel implements Model {

  private static final int CONDENSE_TOKENS = 512;
  private static final int MNEMONIC_TOKENS = 256;
  private static final int FOLLOW_UP_TOKENS = 1024;
  private static final int TRANSLATE_TOKENS = 4096;
  private static final int UNAUTHORIZED = 401;
  private static final int FORBIDDEN = 403;
  private static final String CUT = "\n\n…";

  private final ChatModel chatModel;
  private final ModelConfig connection;

  ProviderModel(ChatModel chatModel, ModelConfig connection) {
    this.chatModel = chatModel;
    this.connection = connection;
  }

  @Override
  public boolean connected() {
    return true;
  }

  @Override
  public boolean evaluatesVoiceAnswers() {
    return false;
  }

  @Override
  public String condense(Card card) throws ModelException {
    return reply(single("condense", cardVariables(card)), CONDENSE_TOKENS);
  }

  @Override
  public String translate(Card card, Locale target) throws ModelException {
    Map<String, Object> variables = cardVariables(card);
    variables.put("language", target.getDisplayLanguage(Locale.ENGLISH));
    return reply(single("translate", variables), TRANSLATE_TOKENS);
  }

  @Override
  public String mnemonic(Card card) throws ModelException {
    return reply(single("mnemonic", cardVariables(card)), MNEMONIC_TOKENS);
  }

  @Override
  public String followUp(Card card, List<FollowUp> earlier, String question) throws ModelException {
    List<ChatMessage> messages = new ArrayList<>();
    messages.add(SystemMessage.from(render("follow-up.system", cardVariables(card))));
    for (FollowUp followUp : earlier) {
      messages.add(UserMessage.from(followUpQuestion(followUp.question())));
      messages.add(AiMessage.from(followUp.reply()));
    }
    messages.add(UserMessage.from(followUpQuestion(question)));
    return reply(messages, FOLLOW_UP_TOKENS);
  }

  @Override
  public VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording) throws ModelException {
    throw new ModelException("A Provider does not evaluate a Voice answer yet.");
  }

  private String reply(List<ChatMessage> messages, int maxOutputTokens) throws ModelException {
    ChatResponse response;
    try {
      response =
          chatModel.chat(
              ChatRequest.builder().messages(messages).maxOutputTokens(maxOutputTokens).build());
    } catch (RuntimeException e) {
      throw failure(e, connection);
    }
    String text = response.aiMessage().text();
    boolean cut = response.finishReason() == FinishReason.LENGTH;
    if (text == null || text.isBlank()) {
      throw new ModelException(
          cut
              ? "The reply hit the length limit before any text."
              : "The Model replied with no text.");
    }
    return cut ? text + CUT : text;
  }

  static ModelCatalog catalog(
      dev.langchain4j.model.catalog.ModelCatalog catalog, ModelConfig connection) {
    return () -> {
      try {
        return catalog.listModels().stream().map(ModelDescription::name).toList();
      } catch (RuntimeException e) {
        throw failure(e, connection);
      }
    };
  }

  private static ModelException failure(RuntimeException e, ModelConfig connection) {
    if (Thread.currentThread().isInterrupted()) {
      return new ModelException("Cancelled: " + detail(e));
    }
    return reason(e)
        .map(reason -> new ModelException(detail(e), reason, connection))
        .orElseGet(() -> new ModelException(detail(e)));
  }

  private static Optional<Reason> reason(RuntimeException e) {
    for (Throwable cause = e; cause != null; cause = cause.getCause()) {
      Reason reason = reasonOf(cause);
      if (reason != null) {
        return Optional.of(reason);
      }
    }
    return Optional.empty();
  }

  private static @Nullable Reason reasonOf(Throwable cause) {
    return switch (cause) {
      case AuthenticationException any -> Reason.KEY_REJECTED;
      case HttpException http
          when http.statusCode() == UNAUTHORIZED || http.statusCode() == FORBIDDEN ->
          Reason.KEY_REJECTED;
      case ModelNotFoundException any -> Reason.NO_SUCH_MODEL;
      case HttpConnectTimeoutException any -> Reason.NOT_REACHABLE;
      case TimeoutException any -> Reason.TIMED_OUT;
      case HttpTimeoutException any -> Reason.TIMED_OUT;
      case UnresolvedModelServerException any -> Reason.NOT_REACHABLE;
      case SocketException any -> Reason.NOT_REACHABLE;
      case UnknownHostException any -> Reason.NOT_REACHABLE;
      case UnresolvedAddressException any -> Reason.NOT_REACHABLE;
      default -> null;
    };
  }

  private static String detail(Throwable e) {
    for (Throwable cause = e; cause != null; cause = cause.getCause()) {
      String message = cause.getMessage();
      Throwable wrapped = cause.getCause();
      if (message != null
          && !message.isBlank()
          && (wrapped == null || !message.equals(wrapped.toString()))) {
        return message;
      }
    }
    for (Throwable cause = e; cause != null; cause = cause.getCause()) {
      if (!(cause instanceof RuntimeException)) {
        return cause.toString();
      }
    }
    return e.toString();
  }

  private static List<ChatMessage> single(String action, Map<String, Object> variables) {
    return List.of(
        SystemMessage.from(render(action + ".system", variables)),
        UserMessage.from(render(action + ".user", variables)));
  }

  private static String followUpQuestion(String question) {
    return render("follow-up.user", Map.of("followUp", question));
  }

  private static Map<String, Object> cardVariables(Card card) {
    Map<String, Object> variables = new HashMap<>();
    variables.put("deck", card.deck());
    variables.put("category", String.join(" > ", card.categoryPath()));
    variables.put("question", card.question());
    variables.put("answer", card.answer());
    return variables;
  }

  private static String render(String template, Map<String, Object> variables) {
    return PromptTemplate.from(load(template)).apply(variables).text().strip();
  }

  private static String load(String template) {
    String path = "prompts/" + template + ".txt";
    try (InputStream in = ProviderModel.class.getResourceAsStream(path)) {
      if (in == null) {
        throw new IllegalStateException("No prompt template " + path);
      }
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }
}
