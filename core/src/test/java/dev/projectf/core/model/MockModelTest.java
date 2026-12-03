package dev.projectf.core.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.projectf.core.library.Card;
import dev.projectf.core.library.CardFormat;
import dev.projectf.core.library.Category;
import dev.projectf.core.library.DemoLibrary;
import dev.projectf.core.library.LibraryScanner;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

final class MockModelTest {

  private static final String MOCK = "(mock reply)";

  private final Model model = Model.mock(Duration.ZERO);
  private final List<Card> demoCards =
      LibraryScanner.fileTree(CardFormat.provisional(), Locale.ENGLISH)
          .scan(DemoLibrary.bundled().copy())
          .categories()
          .stream()
          .map(Category::decks)
          .map(List::getFirst)
          .flatMap(deck -> deck.cards().stream())
          .toList();
  private final Card firstJavaCard =
      demoCards.stream().filter(card -> card.deck().equals("Core Java")).findFirst().orElseThrow();
  private final Card otherCard =
      new Card("What is a monad?", "A monoid in the category of endofunctors.", "FP", List.of());

  @Test
  @Timeout(10)
  void anInterruptedCallStopsWaitingAtOnceAndKeepsTheInterrupt() {
    Model slow = Model.mock(Duration.ofHours(1));
    Thread.currentThread().interrupt();

    assertThatThrownBy(() -> slow.mnemonic(otherCard)).isInstanceOf(ModelException.class);
    assertThat(Thread.interrupted()).isTrue();
  }

  @Test
  void saysTheModelIsConnected() {
    assertThat(model.connected()).isTrue();
  }

  @Test
  void condensesEveryDemoCardIntoItsOwnCannedKeyPoints() throws ModelException {
    assertThat(demoCards)
        .hasSize(10)
        .extracting(model::condense)
        .doesNotHaveDuplicates()
        .noneMatch(reply -> reply.contains(MOCK));
    assertThat(model.condense(firstJavaCard)).startsWith("- `==` compares references");
  }

  @Test
  void translatesEveryDemoCardIntoItsOwnCannedPolish() throws ModelException {
    assertThat(demoCards)
        .extracting(card -> model.translate(card, Locale.forLanguageTag("pl")))
        .doesNotHaveDuplicates()
        .noneMatch(reply -> reply.contains(MOCK));
    assertThat(model.translate(firstJavaCard, Locale.forLanguageTag("pl")))
        .startsWith("`==` porównuje dwie referencje");
  }

  @Test
  void translatesADemoCardIntoEnglishAsItsOwnAnswer() {
    assertThat(demoCards)
        .extracting(card -> model.translate(card, Locale.ENGLISH))
        .containsExactlyElementsOf(demoCards.stream().map(Card::answer).toList());
  }

  @Test
  void givesEveryDemoCardItsOwnCannedMnemonic() throws ModelException {
    assertThat(demoCards)
        .extracting(model::mnemonic)
        .doesNotHaveDuplicates()
        .noneMatch(reply -> reply.contains(MOCK));
    assertThat(model.mnemonic(firstJavaCard)).contains("same box?");
  }

  @Test
  void repliesToAnyOtherCardWithATemplateNamingTheActionAndQuotingTheQuestion()
      throws ModelException {
    assertThat(model.condense(otherCard)).contains("**Condense** " + MOCK, "> What is a monad?");
    assertThat(model.translate(otherCard, Locale.forLanguageTag("pl")))
        .contains("**Translate into Polish** " + MOCK, "> What is a monad?");
    assertThat(model.translate(otherCard, Locale.ENGLISH))
        .contains("**Translate into English** " + MOCK, "> What is a monad?");
    assertThat(model.mnemonic(otherCard)).contains("**Mnemonic** " + MOCK, "> What is a monad?");
  }

  @Test
  void matchesADemoQuestionOnlyInItsOwnDeck() throws ModelException {
    Card moved =
        new Card(firstJavaCard.question(), firstJavaCard.answer(), "My Java", List.of("Java"));

    assertThat(model.condense(moved)).contains(MOCK, "> " + firstJavaCard.question());
  }

  @Test
  void repliesToAFollowUpQuotingItsQuestionAndCountingTheEarlierOnes() throws ModelException {
    String reply =
        model.followUp(otherCard, List.of(new FollowUp("Why?", "Because.")), "Show me an example.");

    assertThat(reply).contains("**Follow-up 2** " + MOCK, "> Show me an example.");
  }

  @Test
  void failsAFollowUpWhoseQuestionContainsFail() {
    assertThatThrownBy(() -> model.followUp(firstJavaCard, List.of(), "Please FAIL now"))
        .isInstanceOf(ModelException.class)
        .hasMessageContaining("\"fail\"");
  }

  @Test
  void evaluatesEveryDemoCardsVoiceAnswerWithItsOwnCannedEvaluationAcrossAllThreeVerdicts()
      throws ModelException {
    Recording recording = new Recording(Duration.ofSeconds(7));

    assertThat(demoCards)
        .extracting(card -> model.evaluateVoiceAnswer(card, recording))
        .doesNotHaveDuplicates()
        .noneMatch(evaluation -> evaluation.feedback().contains(MOCK))
        .extracting(VoiceEvaluation::verdict)
        .containsOnly(Verdict.values());
    assertThat(model.evaluateVoiceAnswer(firstJavaCard, recording))
        .extracting(VoiceEvaluation::verdict, VoiceEvaluation::score)
        .containsExactly(Verdict.CORRECT, 90);
  }

  @Test
  void evaluatesAnyOtherCardsVoiceAnswerAsPartlyCorrectAtHalfWithATemplate() throws ModelException {
    VoiceEvaluation evaluation =
        model.evaluateVoiceAnswer(otherCard, new Recording(Duration.ofSeconds(3)));

    assertThat(evaluation)
        .extracting(VoiceEvaluation::verdict, VoiceEvaluation::score)
        .containsExactly(Verdict.PARTLY_CORRECT, 50);
    assertThat(evaluation.feedback()).contains("**Voice answer** " + MOCK, "> What is a monad?");
  }

  @Test
  void repliesOnlyAfterItsDelay() throws ModelException {
    long start = System.nanoTime();

    Model.mock(Duration.ofMillis(100)).condense(otherCard);

    assertThat(Duration.ofNanos(System.nanoTime() - start))
        .isGreaterThanOrEqualTo(Duration.ofMillis(100));
  }
}
