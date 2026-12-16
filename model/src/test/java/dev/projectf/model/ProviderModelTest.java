package dev.projectf.model;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import dev.projectf.core.library.Card;
import dev.projectf.core.model.FollowUp;
import dev.projectf.core.model.Model;
import dev.projectf.core.model.ModelConfig;
import dev.projectf.core.model.ModelException;
import dev.projectf.core.model.ModelException.Reason;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

final class ProviderModelTest {

  private static final Card HEAP =
      new Card("What is the heap?", "Shared memory", "Memory", List.of("Java", "JVM"));

  private static final String OLLAMA_REPLY =
      """
      {"id":"chatcmpl-1","object":"chat.completion","created":1765900000,\
      "model":"qwen3.5:9b","system_fingerprint":"fp_ollama","choices":[{"index":0,\
      "message":{"role":"assistant","content":"The reply"},"finish_reason":"FINISH"}],\
      "usage":{"prompt_tokens":120,"completion_tokens":40,"total_tokens":160}}\
      """;

  private static final String SERVER_ERROR =
      """
      {"error":{"message":"model runner has unexpectedly stopped","type":"api_error"}}\
      """;

  private final List<String> requests = new CopyOnWriteArrayList<>();
  private HttpServer server;
  private final CountDownLatch release = new CountDownLatch(1);
  private int status = 200;
  private String finishReason = "stop";
  private @Nullable String errorBody;
  private Duration holdHeaders = Duration.ZERO;

  @BeforeEach
  void startServer() throws IOException {
    server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
    server.createContext("/v1/chat/completions", this::answer);
    server.start();
  }

  @AfterEach
  void stopServer() {
    release.countDown();
    server.stop(0);
  }

  @Test
  void condenseSendsTheCardInItsTemplatesWithItsLimitAndThinkingOff() throws ModelException {
    assertThat(model(ModelConfig.Provider.OLLAMA).condense(HEAP)).isEqualTo("The reply");

    assertThat(requests)
        .singleElement()
        .satisfies(body ->
            assertThat(body)
                .contains(inJsonString("You condense the answer of a flashcard to its key points"))
                .contains(inJsonString("<deck>Memory</deck>\n<category>Java > JVM</category>"))
                .contains(inJsonString("<question>\nWhat is the heap?\n</question>"))
                .contains(inJsonString("<answer>\nShared memory\n</answer>"))
                .contains("\"max_tokens\" : 512")
                .contains("\"reasoning_effort\" : \"none\"")
                .contains("\"model\" : \"qwen3.5:9b\"")
                .doesNotContain("\"temperature\"", "\"top_p\"", "\"top_k\""));
  }

  @Test
  void mnemonicSendsItsTemplatesWithItsLimit() throws ModelException {
    model(ModelConfig.Provider.OLLAMA).mnemonic(HEAP);

    assertThat(requests)
        .singleElement()
        .satisfies(body ->
            assertThat(body)
                .contains(inJsonString("You write a mnemonic for a flashcard"))
                .contains(inJsonString("<question>\nWhat is the heap?\n</question>"))
                .contains("\"max_tokens\" : 256"));
  }

  @Test
  void translateNamesTheTargetLanguageInEnglishWithItsLimit() throws ModelException {
    model(ModelConfig.Provider.OLLAMA).translate(HEAP, Locale.forLanguageTag("pl"));

    assertThat(requests)
        .singleElement()
        .satisfies(body ->
            assertThat(body)
                .contains(inJsonString("You translate the answer of a flashcard into Polish."))
                .contains(inJsonString("<answer>\nShared memory\n</answer>"))
                .contains("\"max_tokens\" : 4096"));
  }

  @Test
  void aFollowUpSendsTheCardAsSystemAndTheEarlierFollowUpsAsTurns() throws ModelException {
    model(ModelConfig.Provider.OLLAMA)
        .followUp(HEAP, List.of(new FollowUp("Why shared?", "All threads see it.")), "And GC?");

    assertThat(requests)
        .singleElement()
        .satisfies(body ->
            assertThat(body)
                .contains(inJsonString("You are a tutor."))
                .contains(inJsonString("<question>\nWhat is the heap?\n</question>"))
                .contains("\"max_tokens\" : 1024")
                .containsSubsequence(
                    "\"role\" : \"system\"",
                    "\"role\" : \"user\"",
                    inJsonString("Why shared?\n\n(Reply in the language of this question.)"),
                    "\"role\" : \"assistant\"",
                    inJsonString("All threads see it."),
                    "\"role\" : \"user\"",
                    inJsonString("And GC?\n\n(Reply in the language of this question.)")));
  }

  @Test
  void openAiCompatibleSendsNoReasoningEffort() throws ModelException {
    model(ModelConfig.Provider.OPENAI_COMPATIBLE).condense(HEAP);

    assertThat(requests)
        .singleElement()
        .satisfies(body ->
            assertThat(body).contains("\"max_tokens\" : 512").doesNotContain("reasoning_effort"));
  }

  @Test
  void aReplyCutAtTheLimitEndsInAnEllipsisParagraph() throws ModelException {
    finishReason = "length";

    assertThat(model(ModelConfig.Provider.OLLAMA).condense(HEAP)).isEqualTo("The reply\n\n…");
  }

  @Test
  void aServerErrorIsOneRequestAndAModelException() {
    status = 500;

    assertThat(failure(model(ModelConfig.Provider.OLLAMA)))
        .extracting(ModelException::reason, ModelException::detail)
        .containsExactly(
            Optional.empty(),
            "{\"error\":{\"message\":\"model runner has unexpectedly stopped\","
                + "\"type\":\"api_error\"}}");
    assertThat(requests).hasSize(1);
  }

  @Test
  void aRefusedConnectionIsNotReachable() throws IOException {
    int closed;
    try (ServerSocket socket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
      closed = socket.getLocalPort();
    }

    assertThat(failure(model(ModelConfig.Provider.OLLAMA, closed, Duration.ofSeconds(5))))
        .extracting(ModelException::reason, ModelException::detail)
        .containsExactly(Optional.of(Reason.NOT_REACHABLE), "java.net.ConnectException");
  }

  @Test
  void aRejectedKeyNamesItsReason() {
    status = 401;
    errorBody = "{\"error\":{\"message\":\"Incorrect API key provided\"}}";

    assertThat(failure(model(ModelConfig.Provider.OPENAI_COMPATIBLE)))
        .extracting(ModelException::reason, ModelException::detail)
        .containsExactly(Optional.of(Reason.KEY_REJECTED), errorBody);
  }

  @Test
  void anUnknownModelNamesItsReason() {
    status = 404;
    errorBody =
        "{\"error\":{\"message\":\"model \\\"qwen3.5:9b\\\" not found, try pulling it first\"}}";

    assertThat(failure(model(ModelConfig.Provider.OLLAMA)))
        .extracting(ModelException::reason, ModelException::detail)
        .containsExactly(Optional.of(Reason.NO_SUCH_MODEL), errorBody);
  }

  @Test
  void noHeadersWithinTheTimeoutIsTimedOut() {
    holdHeaders = Duration.ofSeconds(3);

    assertThat(failure(model(ModelConfig.Provider.OLLAMA, port(), Duration.ofMillis(300))))
        .extracting(ModelException::reason, ModelException::detail)
        .containsExactly(Optional.of(Reason.TIMED_OUT), "request timed out");
  }

  @Test
  void aRateLimitShowsItsRealCause() {
    status = 429;
    errorBody = "{\"error\":{\"message\":\"Rate limit reached for requests\"}}";

    assertThat(failure(model(ModelConfig.Provider.OPENAI_COMPATIBLE)))
        .extracting(ModelException::reason, ModelException::detail)
        .containsExactly(Optional.empty(), errorBody);
    assertThat(requests).hasSize(1);
  }

  @Test
  void anUnparseableReplyShowsItsRealCause() {
    errorBody = "<html>Bad gateway</html>";

    ModelException failure = failure(model(ModelConfig.Provider.OLLAMA));

    assertThat(failure.reason()).isEmpty();
    assertThat(failure.detail())
        .startsWith("Unexpected character ('<' (code 60))")
        .endsWith("…")
        .hasSize(200);
  }

  @Test
  @SuppressWarnings("Interruption")
  void aCallInterruptedWhileTheServerHoldsItsHeadersStopsAtOnce()
      throws InterruptedException, ExecutionException, TimeoutException {
    holdHeaders = Duration.ofSeconds(30);
    Model model = model(ModelConfig.Provider.OLLAMA);
    CompletableFuture<ModelException> thrown = new CompletableFuture<>();
    CompletableFuture<Boolean> flag = new CompletableFuture<>();
    Thread call =
        Thread.ofVirtual()
            .start(() -> {
              thrown.complete(failure(model));
              flag.complete(Thread.currentThread().isInterrupted());
            });
    while (requests.isEmpty()) {
      Thread.onSpinWait();
    }

    call.interrupt();

    assertThat(thrown.get(2, TimeUnit.SECONDS).reason()).isEmpty();
    assertThat(flag.get(2, TimeUnit.SECONDS)).isTrue();
  }

  @Test
  void aProviderDoesNotEvaluateVoiceAnswers() {
    assertThat(model(ModelConfig.Provider.OLLAMA).evaluatesVoiceAnswers()).isFalse();
  }

  private Model model(ModelConfig.Provider provider) {
    return model(provider, port(), Duration.ofSeconds(5));
  }

  private static Model model(ModelConfig.Provider provider, int port, Duration timeout) {
    String endpoint = "http://localhost:" + port + "/v1";
    return Models.of(new ModelConfig(provider, endpoint, "qwen3.5:9b", timeout));
  }

  private int port() {
    return server.getAddress().getPort();
  }

  private static ModelException failure(Model model) {
    try {
      model.mnemonic(HEAP);
    } catch (ModelException e) {
      return e;
    }
    throw new AssertionError("The call did not fail");
  }

  private void answer(HttpExchange exchange) throws IOException {
    requests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
    try {
      release.await(holdHeaders.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
    String reply = status == 200 ? OLLAMA_REPLY.replace("FINISH", finishReason) : SERVER_ERROR;
    byte[] body = (errorBody == null ? reply : errorBody).getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().add("Content-Type", "application/json");
    exchange.sendResponseHeaders(status, body.length);
    try (OutputStream out = exchange.getResponseBody()) {
      out.write(body);
    }
  }

  private static String inJsonString(String text) {
    return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
  }
}
