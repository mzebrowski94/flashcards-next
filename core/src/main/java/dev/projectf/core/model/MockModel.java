package dev.projectf.core.model;

import dev.projectf.core.library.Card;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

final class MockModel implements Model {

  private final Duration delay;

  MockModel(Duration delay) {
    this.delay = delay;
  }

  @Override
  public boolean connected() {
    return true;
  }

  @Override
  public String condense(Card card) {
    await();
    CannedReplies canned = DemoReplies.of(card);
    return canned != null
        ? canned.condensed()
        : template("Condense", card.question(), "- The key points of the answer would be here.");
  }

  @Override
  public String translate(Card card, Locale target) {
    await();
    CannedReplies canned = DemoReplies.of(card);
    boolean polish = target.getLanguage().equals("pl");
    if (canned != null) {
      return polish ? canned.polish() : card.answer();
    }
    String language = target.getDisplayLanguage(Locale.ENGLISH);
    return template(
        "Translate into " + language,
        card.question(),
        "The answer in " + language + " would be here.");
  }

  @Override
  public String mnemonic(Card card) {
    await();
    CannedReplies canned = DemoReplies.of(card);
    return canned != null
        ? canned.mnemonic()
        : template("Mnemonic", card.question(), "A short memory aid would be here.");
  }

  @Override
  public String followUp(Card card, List<FollowUp> earlier, String question) throws ModelException {
    await();
    if (question.toLowerCase(Locale.ROOT).contains("fail")) {
      throw new ModelException("The mock Model fails every question that contains \"fail\".");
    }
    return template(
        "Follow-up " + (earlier.size() + 1),
        question,
        "A real Model would answer this question about the Card here.");
  }

  @Override
  public VoiceEvaluation evaluateVoiceAnswer(Card card, Recording recording) {
    await();
    CannedReplies canned = DemoReplies.of(card);
    return canned != null
        ? canned.evaluation()
        : new VoiceEvaluation(
            Verdict.PARTLY_CORRECT,
            50,
            template("Voice answer", card.question(), "What the answer missed would be here."),
            "What a real Model heard would be here.");
  }

  private void await() {
    CompletableFuture.runAsync(
            () -> {}, CompletableFuture.delayedExecutor(delay.toNanos(), TimeUnit.NANOSECONDS))
        .join();
  }

  private static String template(String action, String quoted, String body) {
    return "**" + action + "** (mock reply) for:\n\n> " + quoted + "\n\n" + body;
  }
}
